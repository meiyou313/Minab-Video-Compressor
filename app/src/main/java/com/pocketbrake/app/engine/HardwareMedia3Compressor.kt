package com.pocketbrake.app.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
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
        val mimeType = when (config.codec) {
            VideoCodec.H264 -> MimeTypes.VIDEO_H264
            VideoCodec.H265 -> MimeTypes.VIDEO_H265
            VideoCodec.AV1 -> MimeTypes.VIDEO_AV1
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
        val targetShort = config.resolution.shortSidePx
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

        val targetBps = (estimate.targetVideoBitrateKbps * 1000).coerceAtLeast(350_000)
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
}
