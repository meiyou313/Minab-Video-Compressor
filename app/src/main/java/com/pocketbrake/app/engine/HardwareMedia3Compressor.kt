package com.pocketbrake.app.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.pocketbrake.app.data.AppBugLogger
import com.pocketbrake.app.model.AudioMode
import com.pocketbrake.app.model.CompressionConfig
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(UnstableApi::class)
class HardwareMedia3Compressor(private val context: Context) {

    data class HwUpdate(
        val progress: Float,
        val writtenBytes: Long
    )

    private val activeTransformer = AtomicReference<Transformer?>(null)
    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun encode(
        video: VideoInfo,
        config: CompressionConfig,
        outputFile: File,
        preview5s: Boolean = false,
        onUpdate: (HwUpdate) -> Unit
    ): File = withContext(Dispatchers.Main) {
        val estimate = HandBrakeCommandBuilder.estimate(video, config)
        val isLosslessStyleCrop = config.outputMode == OutputMode.FREEFORM_CROP && !config.cropForceReencode
        val sourceIsHevc = video.videoCodec.contains("hevc", ignoreCase = true) ||
            video.videoCodec.contains("265", ignoreCase = true) ||
            video.videoCodec.contains("hvc", ignoreCase = true)
        val mimeType = if (isLosslessStyleCrop && sourceIsHevc) {
            MimeTypes.VIDEO_H265
        } else {
            when (config.codec) {
                VideoCodec.H264 -> MimeTypes.VIDEO_H264
                VideoCodec.H265 -> MimeTypes.VIDEO_H265
                VideoCodec.AV1 -> MimeTypes.VIDEO_AV1
            }
        }

        val sourceUri = requireNotNull(video.uri) { "Missing video Uri" }
        val mediaItemBuilder = MediaItem.Builder().setUri(sourceUri)
        val totalMs = video.durationMs.coerceAtLeast(1000L)
        if (preview5s) {
            val startMs = (totalMs * 0.35f).toLong().coerceAtLeast(0L)
            val endMs = (startMs + 5000L).coerceAtMost(totalMs)
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
        } else if (config.trimStartMs > 0L || (config.trimEndMs != null && config.trimEndMs < totalMs)) {
            val startMs = config.trimStartMs.coerceIn(0L, totalMs - 1000L)
            val endMs = (config.trimEndMs ?: totalMs).coerceIn(startMs + 1000L, totalMs)
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
        }

        val videoEffects = mutableListOf<Effect>()
        if (config.freeformCrop.isActive) {
            val ndc = toMedia3CropNdc(config.freeformCrop)
            videoEffects.add(Crop(ndc[0], ndc[1], ndc[2], ndc[3]))
        }
        val targetShort = HandBrakeCommandBuilder.effectiveTargetShortSide(config)
        if (targetShort != null && video.shortSide > targetShort) {
            videoEffects.add(Presentation.createForShortSide(targetShort))
        }

        val editedBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
            .setRemoveAudio(config.audioMode == AudioMode.MUTE)
            .setEffects(Effects(emptyList(), videoEffects))

        config.framerate.fps?.let { targetFps ->
            if (video.fps > targetFps + 1f) {
                editedBuilder.setFrameRate(targetFps)
            }
        }

        val targetBps = if (isLosslessStyleCrop) {
            HandBrakeCommandBuilder.computeProportionalCropVideoKbps(video, config, forHardwareMediaCodec = true) * 1000
        } else {
            (estimate.targetVideoBitrateKbps * 1000).coerceAtLeast(250_000)
        }
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(targetBps)
                    .build()
            )
            .setEnableFallback(true)
            .build()

        if (outputFile.exists()) outputFile.delete()

        suspendCancellableCoroutine { cont ->
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(mimeType)
                .setEncoderFactory(encoderFactory)
                .setLooper(Looper.getMainLooper())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        activeTransformer.set(null)
                        if (cont.isActive) {
                            if (outputFile.exists() && outputFile.length() > 0L) {
                                cont.resume(outputFile)
                            } else {
                                cont.resumeWithException(IllegalStateException("Media3 output empty"))
                            }
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        activeTransformer.set(null)
                        AppBugLogger.logError(
                            category = "MEDIA3",
                            title = "Hardware encode failed: ${video.displayName}",
                            details = buildString {
                                appendLine("ErrorCode: ${exportException.errorCodeName} (${exportException.errorCode})")
                                appendLine("Codec: ${config.codec.label} | Mime: $mimeType | TargetBps: $targetBps | Resolution: ${config.resolution}")
                                appendLine("Message: ${exportException.message ?: "(none)"}")
                                append(exportException.stackTraceToString())
                            }
                        )
                        if (cont.isActive) {
                            cont.resumeWithException(exportException)
                        }
                    }
                })
                .build()

            activeTransformer.set(transformer)
            transformer.start(editedBuilder.build(), outputFile.absolutePath)

            val pollJob = kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
                val holder = ProgressHolder()
                while (isActive && cont.isActive) {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        val frac = (holder.progress / 100f).coerceIn(0f, 0.99f)
                        val bytes = if (outputFile.exists()) outputFile.length() else 0L
                        onUpdate(HwUpdate(progress = frac, writtenBytes = bytes))
                    }
                    delay(160L)
                }
            }

            cont.invokeOnCancellation {
                pollJob.cancel()
                mainHandler.post {
                    activeTransformer.getAndSet(null)?.cancel()
                }
            }
        }
    }

    fun cancel() {
        mainHandler.post {
            activeTransformer.getAndSet(null)?.cancel()
        }
    }

    companion object {
        /**
         * Converts normalized [0..1] top-left crop coordinates into Media3 NDC [-1..1]
         * order: [left, right, bottom, top].
         */
        fun toMedia3CropNdc(fc: FreeformCropRect): FloatArray {
            val ndcLeft = (-1f + 2f * fc.left).coerceIn(-1f, 0.85f)
            val ndcRight = (-1f + 2f * fc.right).coerceIn(ndcLeft + 0.1f, 1f)
            val ndcTop = (1f - 2f * fc.top).coerceIn(-0.85f, 1f)
            val ndcBottom = (1f - 2f * fc.bottom).coerceIn(-1f, ndcTop - 0.1f)
            return floatArrayOf(ndcLeft, ndcRight, ndcBottom, ndcTop)
        }
    }
}
