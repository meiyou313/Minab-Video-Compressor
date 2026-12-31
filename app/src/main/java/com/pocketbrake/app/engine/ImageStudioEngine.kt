package com.pocketbrake.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.res.ResourcesCompat
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.R
import com.pocketbrake.app.data.PreferencesAndHistoryRepository
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.AudioVisualStyle
import com.pocketbrake.app.model.CompressionEngine
import com.pocketbrake.app.model.CompressionRecord
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageBatchResult
import com.pocketbrake.app.model.ImageItemConvertConfig
import com.pocketbrake.app.model.ImageOutputFormat
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.model.OutputContainer
import com.pocketbrake.app.model.OutputMediaKind
import com.pocketbrake.app.model.OutputMode
import com.pocketbrake.app.model.PickedImageInfo
import com.pocketbrake.app.model.SlideshowCompressionOptions
import com.pocketbrake.app.model.VideoCodec
import com.pocketbrake.app.model.WatermarkFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.pow
import kotlin.math.roundToInt

data class SlideshowProgress(
    val fraction: Float,
    val label: String,
    val elapsedSec: Int = 0,
    val etaSec: Int = 0
)

data class SlideshowOutput(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val durationSec: Float
)

class ImageStudioEngine(private val context: Context) {

    private val activeSession = AtomicReference<FFmpegSession?>(null)

    fun cancel() {
        activeSession.getAndSet(null)?.let { session ->
            runCatching { FFmpegKit.cancel(session.sessionId) }
        }
    }

    suspend fun inspectImage(uri: Uri): PickedImageInfo = withContext(Dispatchers.IO) {
        val name = MediaStoreOutputManager.resolveRealDisplayName(context, uri, "photo.jpg")
        val size = querySize(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        }
        PickedImageInfo(
            uri = uri,
            displayName = name,
            sizeBytes = size,
            width = bounds.outWidth.coerceAtLeast(0),
            height = bounds.outHeight.coerceAtLeast(0)
        )
    }

    suspend fun decodeOrientedBitmap(uri: Uri, maxEdgeHint: Int = 2560): Bitmap = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        var sample = 1
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxOrig > 0 && maxEdgeHint > 0) {
            while (maxOrig / sample > maxEdgeHint * 1.4f) {
                sample *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = runCatching {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()

        if (bmp == null) {
            // Fallback via bundled FFmpeg for exotic HEIC/BMP/GIF inputs
            val tmpIn = File(context.cacheDir, "minab_img_in_${System.nanoTime()}.img")
            val tmpPng = File(context.cacheDir, "minab_img_dec_${System.nanoTime()}.png")
            try {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    tmpIn.outputStream().use { out -> inp.copyTo(out) }
                }
                val session = FFmpegKit.executeWithArguments(
                    arrayOf("-y", "-i", tmpIn.absolutePath, "-vframes", "1", tmpPng.absolutePath)
                )
                if (ReturnCode.isSuccess(session.returnCode) && tmpPng.exists()) {
                    bmp = BitmapFactory.decodeFile(tmpPng.absolutePath)
                }
            } finally {
                runCatching { tmpIn.delete() }
                runCatching { tmpPng.delete() }
            }
        }

        val decoded = bmp ?: error("Could not decode image")

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { inp ->
                ExifInterface(inp).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return@withContext decoded
        }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        rotated
    }

    suspend fun processBatchImages(
        images: List<PickedImageInfo>,
        format: ImageOutputFormat,
        quality: Int,
        targetKb: Int?,
        resizePreset: ImageResizePreset,
        customW: Int?,
        customH: Int?,
        aspectCrop: AspectCropPreset,
        freeformCrop: FreeformCropRect,
        watermarkText: String,
        watermarkFont: WatermarkFont,
        watermarkImageUri: Uri?,
        wmX: Float,
        wmY: Float,
        wmOpacity: Float,
        wmScale: Float = 1.0f,
        stripExif: Boolean = true,
        perImageOverrides: Map<Int, ImageItemConvertConfig> = emptyMap(),
        onProgress: (Float, String) -> Unit
    ): ImageBatchResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val savedUris = mutableListOf<Uri>()
        var totalOrig = 0L
        var totalOut = 0L
        var firstOutUri: Uri? = null
        var firstOrigBytes = 0L
        var firstOutBytes = 0L
        val usedMimeTypes = mutableSetOf<String>()

        val logoBmp = watermarkImageUri?.let { runCatching { decodeOrientedBitmap(it, 640) }.getOrNull() }

        fun compressFormatFor(fmt: ImageOutputFormat): Bitmap.CompressFormat = when (fmt) {
            ImageOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
            ImageOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageOutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }

        try {
            images.forEachIndexed { idx, img ->
                val startMs = System.currentTimeMillis()
                onProgress(idx.toFloat() / images.size.coerceAtLeast(1), img.displayName)
                val ov = perImageOverrides[idx]
                val itemFormat = ov?.format ?: format
                val itemQuality = if (ov != null) {
                    if (ov.compressEnabled) ov.quality else 95
                } else {
                    quality
                }
                val itemTargetKb = if (ov != null) {
                    if (ov.compressEnabled && itemFormat != ImageOutputFormat.PNG) ov.targetKb else null
                } else {
                    targetKb
                }
                val itemResizePreset = ov?.resizePreset ?: resizePreset
                val compressFmt = compressFormatFor(itemFormat)
                var working = decodeOrientedBitmap(img.uri, maxEdgeHint = 3200)
                val tempOut = File(context.cacheDir, "minab_img_out_${System.nanoTime()}.${itemFormat.ext}")

                try {
                    // 1. Crop (freeform takes priority over aspect preset)
                    if (freeformCrop.isActive) {
                        val x = (working.width * freeformCrop.left.coerceIn(0f, 0.85f)).roundToInt()
                        val y = (working.height * freeformCrop.top.coerceIn(0f, 0.85f)).roundToInt()
                        val w = (working.width * freeformCrop.widthFraction).roundToInt().coerceIn(16, working.width - x)
                        val h = (working.height * freeformCrop.heightFraction).roundToInt().coerceIn(16, working.height - y)
                        val cropped = Bitmap.createBitmap(working, x, y, w, h)
                        if (cropped !== working) working.recycle()
                        working = cropped
                    } else if (aspectCrop != AspectCropPreset.NONE && aspectCrop.ratio != null) {
                        val r = aspectCrop.ratio
                        val curR = working.width.toFloat() / working.height.coerceAtLeast(1)
                        val (cw, ch) = if (curR > r) {
                            (working.height * r).roundToInt() to working.height
                        } else {
                            working.width to (working.width / r).roundToInt()
                        }
                        val x = ((working.width - cw) / 2).coerceAtLeast(0)
                        val y = ((working.height - ch) / 2).coerceAtLeast(0)
                        val cropped = Bitmap.createBitmap(working, x, y, cw.coerceAtLeast(16), ch.coerceAtLeast(16))
                        if (cropped !== working) working.recycle()
                        working = cropped
                    }

                    // 2. Resize
                    val (targetW, targetH) = computeResizedDimensions(working.width, working.height, itemResizePreset, customW, customH)
                    if (targetW != working.width || targetH != working.height) {
                        val scaled = Bitmap.createScaledBitmap(working, targetW, targetH, true)
                        if (scaled !== working) working.recycle()
                        working = scaled
                    }
                    val outW = working.width
                    val outH = working.height

                    // 3. Watermark (text + logo can now coexist cleanly & respect wmScale!)
                    val trimmedText = watermarkText.trim()
                    if (trimmedText.isNotEmpty() || logoBmp != null) {
                        val mutable = working.copy(Bitmap.Config.ARGB_8888, true)
                        if (mutable !== working) working.recycle()
                        drawWatermark(mutable, trimmedText, watermarkFont, logoBmp, wmX, wmY, wmOpacity, wmScale)
                        working = mutable
                    }

                    // 4. Encode
                    val encodedBytes = if (itemTargetKb != null && itemFormat != ImageOutputFormat.PNG) {
                        encodeToTargetKb(working, compressFmt, itemTargetKb)
                    } else {
                        val baos = ByteArrayOutputStream()
                        working.compress(compressFmt, itemQuality.coerceIn(10, 100), baos)
                        baos.toByteArray()
                    }
                    tempOut.writeBytes(encodedBytes)

                    // 5. Preserve original EXIF metadata when stripExif == false on JPG output
                    if (!stripExif && itemFormat == ImageOutputFormat.JPG) {
                        copySafeExifTags(img.uri, tempOut)
                    }

                    val finalBytes = tempOut.length().coerceAtLeast(encodedBytes.size.toLong())
                    val imgOpTag = when {
                        watermarkText.isNotBlank() || watermarkImageUri != null -> "watermark"
                        freeformCrop.isActive || aspectCrop != AspectCropPreset.NONE -> "crop"
                        itemFormat.ext != img.displayName.substringAfterLast('.', "").lowercase() -> "convert"
                        else -> "compress"
                    }
                    val seq = prefsRepo.consumeNextOpSeq(imgOpTag)
                    val outBaseName = MediaStoreOutputManager.formatSequentialName(img.displayName, seq, imgOpTag)
                    val savedUri = outputManager.saveCustomFile(
                        tempFile = tempOut,
                        displayNameBase = img.displayName,
                        ext = itemFormat.ext,
                        mimeType = itemFormat.mimeType,
                        targetDir = MediaStoreOutputManager.MediaTargetDir.PICTURES,
                        customFileName = outBaseName
                    )
                    val finalFileName = "$outBaseName.${itemFormat.ext}"
                    savedUris.add(savedUri)
                    usedMimeTypes.add(itemFormat.mimeType)
                    totalOrig += img.sizeBytes
                    totalOut += finalBytes
                    if (idx == 0) {
                        firstOutUri = savedUri
                        firstOrigBytes = img.sizeBytes
                        firstOutBytes = finalBytes
                    }
                    runCatching {
                        prefsRepo.addCompressionRecord(
                            CompressionRecord(
                                id = UUID.randomUUID().toString(),
                                fileName = finalFileName,
                                sourceUriString = img.uri.toString(),
                                outputUriString = savedUri.toString(),
                                originalBytes = img.sizeBytes,
                                compressedBytes = finalBytes,
                                engine = CompressionEngine.SOFTWARE_FFMPEG,
                                codec = VideoCodec.H264,
                                resolutionLabel = "${outW}×${outH}",
                                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                                timestampMs = System.currentTimeMillis(),
                                outputContainer = OutputContainer.MP4,
                                outputMimeType = itemFormat.mimeType,
                                outputMode = OutputMode.EXPORT_WEBP,
                                disableSplitCompare = true,
                                sourceResolutionLabel = "${img.width}×${img.height}"
                            )
                        )
                    }
                } finally {
                    working.recycle()
                    runCatching { tempOut.delete() }
                }
            }
        } finally {
            logoBmp?.recycle()
        }

        onProgress(1f, "${savedUris.size} photo(s)")
        val resultMime = if (usedMimeTypes.size == 1) usedMimeTypes.first() else "image/*"
        ImageBatchResult(
            processedCount = savedUris.size,
            totalOriginalBytes = totalOrig,
            totalOutputBytes = totalOut,
            savedUris = savedUris,
            firstOriginalUri = images.firstOrNull()?.uri,
            firstOutputUri = firstOutUri,
            firstOriginalBytes = firstOrigBytes,
            firstOutputBytes = firstOutBytes,
            outputMimeType = resultMime
        )
    }

    suspend fun createSlideshowVideo(
        images: List<PickedImageInfo>,
        musicUris: List<Uri> = emptyList(),
        secondsPerPhoto: Float = 2.5f,
        matchAudioDuration: Boolean = false,
        totalAudioDurationSec: Float = 0f,
        aspectPreset: AspectCropPreset = AspectCropPreset.R16_9,
        visualStyle: AudioVisualStyle = AudioVisualStyle.STATIC_COVER,
        crossfadeEnabled: Boolean = true,
        compression: SlideshowCompressionOptions = SlideshowCompressionOptions(),
        onProgress: (SlideshowProgress) -> Unit
    ): SlideshowOutput = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val prefsRepo = PreferencesAndHistoryRepository(context)
        val shortSide = if (compression.enabled) compression.maxShortSide.coerceIn(360, 1080) else 720
        val (outW, outH) = when (aspectPreset) {
            AspectCropPreset.R9_16 -> ((shortSide / 2) * 2) to ((((shortSide * 16f / 9f).roundToInt()) / 2) * 2)
            AspectCropPreset.R1_1 -> ((shortSide / 2) * 2) to ((shortSide / 2) * 2)
            AspectCropPreset.R4_5 -> ((shortSide / 2) * 2) to ((((shortSide * 5f / 4f).roundToInt()) / 2) * 2)
            else -> ((((shortSide * 16f / 9f).roundToInt()) / 2) * 2) to ((shortSide / 2) * 2)
        }
        val stagedFrames = mutableListOf<File>()
        val stagedMusicFiles = mutableListOf<File>()
        val tempOut = File(context.cacheDir, "minab_slide_${System.currentTimeMillis()}.mp4")
        val jobStartMs = System.currentTimeMillis()

        try {
            images.forEachIndexed { idx, img ->
                val frac = (idx.toFloat() / images.size.coerceAtLeast(1)) * 0.25f
                val elapsed = ((System.currentTimeMillis() - jobStartMs) / 1000L).toInt()
                onProgress(SlideshowProgress(frac, img.displayName, elapsed, 0))
                val bmp = decodeOrientedBitmap(img.uri, maxEdgeHint = maxOf(outW, outH))
                val frame = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(frame)
                // Subtle tinted backdrop from center-cropped scaled bitmap so non-matching aspect ratios look polished
                val bgScale = maxOf(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height)
                val bgW = (bmp.width * bgScale).roundToInt().coerceAtLeast(outW)
                val bgH = (bmp.height * bgScale).roundToInt().coerceAtLeast(outH)
                val bgScaled = Bitmap.createScaledBitmap(bmp, bgW, bgH, true)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 105 }
                canvas.drawColor(android.graphics.Color.rgb(14, 15, 18))
                canvas.drawBitmap(bgScaled, (outW - bgW) / 2f, (outH - bgH) / 2f, bgPaint)
                if (bgScaled !== bmp) bgScaled.recycle()

                val scale = minOf(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height)
                val dw = (bmp.width * scale).roundToInt()
                val dh = (bmp.height * scale).roundToInt()
                val left = (outW - dw) / 2f
                val top = (outH - dh) / 2f
                val scaled = Bitmap.createScaledBitmap(bmp, dw.coerceAtLeast(1), dh.coerceAtLeast(1), true)
                canvas.drawBitmap(scaled, left, top, null)
                if (scaled !== bmp) scaled.recycle()
                bmp.recycle()

                val jpgFile = File(context.cacheDir, "minab_slide_f_${System.nanoTime()}_$idx.jpg")
                jpgFile.outputStream().use { out -> frame.compress(Bitmap.CompressFormat.JPEG, 92, out) }
                frame.recycle()
                stagedFrames.add(jpgFile)
            }

            musicUris.forEachIndexed { idx, uri ->
                val mf = File(context.cacheDir, "minab_slide_bgm_${System.nanoTime()}_$idx.audio")
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        mf.outputStream().use { out -> inp.copyTo(out) }
                    }
                }
                if (mf.exists() && mf.length() > 0L) stagedMusicFiles.add(mf)
            }

            val hasAudio = stagedMusicFiles.isNotEmpty()
            val useXfade = crossfadeEnabled && stagedFrames.size >= 2
            val xfadeDur = if (useXfade) 0.5f else 0f
            val rawDur = if (matchAudioDuration && hasAudio && totalAudioDurationSec > 1.2f) {
                val n = stagedFrames.size.coerceAtLeast(1)
                ((totalAudioDurationSec + (n - 1) * xfadeDur) / n).coerceIn(1.2f, 3600f)
            } else {
                secondsPerPhoto.coerceIn(1.2f, 15f)
            }
            val effectiveXfade = useXfade && rawDur >= 1.5f
            val effXfadeDur = if (effectiveXfade) 0.5f else 0f
            val totalDurSec = if (effectiveXfade) {
                (stagedFrames.size * rawDur - (stagedFrames.size - 1) * effXfadeDur).coerceAtLeast(1.5f)
            } else {
                (stagedFrames.size * rawDur).coerceAtLeast(1.5f)
            }

            val isSingleStatic = stagedFrames.size == 1 && visualStyle == AudioVisualStyle.STATIC_COVER
            val fps = if (isSingleStatic) 2 else if (visualStyle == AudioVisualStyle.KEN_BURNS_ZOOM) 20 else 20
            val crf = if (compression.enabled) compression.crf.coerceIn(18, 34) else 25
            val vCodec = if (compression.enabled && compression.codec == VideoCodec.H265) "libx265" else "libx264"
            val aBitrateKbps = if (compression.enabled) compression.audioBitrateKbps.coerceIn(48, 256) else 128

            val args = mutableListOf("-y")
            stagedFrames.forEach { f ->
                args.add("-loop")
                args.add("1")
                args.add("-framerate")
                args.add(fps.toString())
                args.add("-t")
                args.add(String.format(Locale.US, "%.2f", rawDur))
                args.add("-i")
                args.add(f.absolutePath)
            }
            val firstMusicIdx = stagedFrames.size
            if (stagedMusicFiles.size == 1) {
                if (!matchAudioDuration) {
                    args.add("-stream_loop")
                    args.add("-1")
                }
                args.add("-i")
                args.add(stagedMusicFiles.first().absolutePath)
            } else if (stagedMusicFiles.size > 1) {
                stagedMusicFiles.forEach { mf ->
                    args.add("-i")
                    args.add(mf.absolutePath)
                }
            }

            val fc = buildString {
                // 1. Video chain
                for (i in stagedFrames.indices) {
                    when (visualStyle) {
                        AudioVisualStyle.KEN_BURNS_ZOOM -> {
                            val zw = ((outW * 1.18f).roundToInt() / 2) * 2
                            val zh = ((outH * 1.18f).roundToInt() / 2) * 2
                            append("[$i:v]scale=$zw:$zh:force_original_aspect_ratio=increase,crop=$zw:$zh,zoompan=z='min(zoom+0.00045,1.14)':d=1:x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':s=${outW}x${outH}:fps=$fps,format=yuv420p,setsar=1[v$i];")
                        }
                        else -> {
                            append("[$i:v]fps=$fps,format=yuv420p,setsar=1[v$i];")
                        }
                    }
                }
                if (effectiveXfade) {
                    var offset = rawDur - effXfadeDur
                    var prev = "[v0]"
                    for (i in 1 until stagedFrames.size) {
                        val outLbl = if (i == stagedFrames.lastIndex) "[vbase]" else "[vx$i]"
                        append("${prev}[v$i]xfade=transition=fade:duration=${String.format(Locale.US, "%.2f", effXfadeDur)}:offset=${String.format(Locale.US, "%.2f", offset)}$outLbl")
                        if (i < stagedFrames.lastIndex) append(";")
                        prev = outLbl
                        offset += rawDur - effXfadeDur
                    }
                } else if (stagedFrames.size == 1) {
                    append("[v0]copy[vbase]")
                } else {
                    for (i in stagedFrames.indices) append("[v$i]")
                    append("concat=n=${stagedFrames.size}:v=1:a=0[vbase]")
                }

                // 2. Audio concat if multiple tracks
                if (stagedMusicFiles.size > 1) {
                    append(";")
                    for (m in stagedMusicFiles.indices) {
                        val mi = firstMusicIdx + m
                        append("[$mi:a]aresample=44100,aformat=channel_layouts=stereo[ma$m];")
                    }
                    for (m in stagedMusicFiles.indices) append("[ma$m]")
                    append("concat=n=${stagedMusicFiles.size}:v=0:a=1[aout]")
                }

                // 3. Optional live waveform overlay
                if (hasAudio && visualStyle == AudioVisualStyle.LIVE_WAVEFORM) {
                    val audioLbl = if (stagedMusicFiles.size > 1) "[aout]" else "[$firstMusicIdx:a]"
                    val waveH = (outH * 0.12f).roundToInt().coerceIn(72, 140).let { (it / 2) * 2 }
                    val waveY = (outH - waveH - (outH * 0.04f).roundToInt()).coerceAtLeast(0)
                    append(";")
                    if (stagedMusicFiles.size > 1) {
                        append("${audioLbl}asplit=2[aenc][awv];")
                        append("[awv]showwaves=s=${outW}x${waveH}:mode=cline:colors=white@0.88:rate=$fps[wave];")
                        append("[vbase][wave]overlay=0:$waveY,format=yuv420p[vout]")
                    } else {
                        append("${audioLbl}showwaves=s=${outW}x${waveH}:mode=cline:colors=white@0.88:rate=$fps[wave];")
                        append("[vbase][wave]overlay=0:$waveY,format=yuv420p[vout]")
                    }
                }
            }

            val vOutLabel = if (hasAudio && visualStyle == AudioVisualStyle.LIVE_WAVEFORM) "[vout]" else "[vbase]"
            val aOutMap = when {
                !hasAudio -> null
                stagedMusicFiles.size > 1 && visualStyle == AudioVisualStyle.LIVE_WAVEFORM -> "[aenc]"
                stagedMusicFiles.size > 1 -> "[aout]"
                else -> "$firstMusicIdx:a:0"
            }

            args.add("-filter_complex")
            args.add(fc)
            args.add("-map")
            args.add(vOutLabel)
            if (aOutMap != null) {
                args.add("-map")
                args.add(aOutMap)
                args.add("-c:a")
                args.add("aac")
                args.add("-b:a")
                args.add("${aBitrateKbps}k")
                args.add("-shortest")
            }
            args.add("-c:v")
            args.add(vCodec)
            if (vCodec == "libx265") {
                args.add("-tag:v")
                args.add("hvc1")
            }
            if (isSingleStatic && vCodec == "libx264") {
                args.add("-tune")
                args.add("stillimage")
            }
            val maxRateKbps = when {
                !compression.enabled -> 1800
                compression.maxShortSide <= 480 -> 900
                compression.maxShortSide >= 1080 -> 3200
                else -> 1800
            }
            args.addAll(
                listOf(
                    "-crf", crf.toString(),
                    "-preset", "veryfast",
                    "-maxrate", "${maxRateKbps}k",
                    "-bufsize", "${maxRateKbps * 2}k",
                    "-pix_fmt", "yuv420p",
                    "-movflags", "+faststart",
                    tempOut.absolutePath
                )
            )

            val encodeStartMs = System.currentTimeMillis()
            val targetDurMs = (totalDurSec * 1000f).coerceAtLeast(1000f)
            suspendCancellableCoroutine<Unit> { cont ->
                var lastEmit = 0L
                val session = FFmpegKit.executeWithArgumentsAsync(
                    args.toTypedArray(),
                    { completed ->
                        activeSession.compareAndSet(completed, null)
                        if (!cont.isActive) return@executeWithArgumentsAsync
                        if (ReturnCode.isSuccess(completed.returnCode)) {
                            cont.resume(Unit)
                        } else if (ReturnCode.isCancel(completed.returnCode)) {
                            cont.cancel()
                        } else {
                            val tail = completed.allLogsAsString?.lines()?.takeLast(3)?.joinToString(" | ").orEmpty()
                            cont.resumeWithException(IllegalStateException("Slideshow render failed: $tail"))
                        }
                    },
                    { /* unused */ },
                    { stats ->
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 250L && cont.isActive) {
                            lastEmit = now
                            val localFrac = (stats.time / targetDurMs.toDouble()).coerceIn(0.0, 0.99).toFloat()
                            val overall = (0.25f + localFrac * 0.73f).coerceIn(0.25f, 0.98f)
                            val elapsedSec = ((now - jobStartMs) / 1000f).coerceAtLeast(0.5f)
                            val stageElapsed = ((now - encodeStartMs) / 1000f).coerceAtLeast(0.5f)
                            val eta = if (localFrac >= 0.03f && stageElapsed >= 2f) {
                                ((stageElapsed / localFrac) * (1f - localFrac)).roundToInt().coerceAtLeast(1)
                            } else 0
                            onProgress(SlideshowProgress(overall, "Rendering slideshow...", elapsedSec.roundToInt(), eta))
                        }
                    }
                )
                activeSession.set(session)
                cont.invokeOnCancellation {
                    activeSession.compareAndSet(session, null)
                    runCatching { FFmpegKit.cancel(session.sessionId) }
                }
            }

            val outBytes = tempOut.length()
            val seq = prefsRepo.consumeNextOpSeq("slideshow")
            val outBaseName = MediaStoreOutputManager.formatSequentialName(images.firstOrNull()?.displayName ?: "Slideshow", seq, "slideshow")
            val savedUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = "Slideshow",
                ext = "mp4",
                mimeType = "video/mp4",
                targetDir = MediaStoreOutputManager.MediaTargetDir.MOVIES,
                customFileName = outBaseName
            )
            val finalName = "$outBaseName.mp4"
            val totalOrig = images.sumOf { it.sizeBytes }
            val totalElapsedMs = System.currentTimeMillis() - jobStartMs
            val outBitrateKbps = if (totalDurSec > 0.5f) ((outBytes * 8.0) / (totalDurSec * 1000.0)).toInt() else 0
            runCatching {
                prefsRepo.addCompressionRecord(
                    CompressionRecord(
                        id = UUID.randomUUID().toString(),
                        fileName = finalName,
                        sourceUriString = images.firstOrNull()?.uri?.toString().orEmpty(),
                        outputUriString = savedUri.toString(),
                        originalBytes = totalOrig,
                        compressedBytes = outBytes,
                        engine = CompressionEngine.SOFTWARE_FFMPEG,
                        codec = if (compression.enabled) compression.codec else VideoCodec.H264,
                        resolutionLabel = "${outW}×${outH}",
                        elapsedMs = totalElapsedMs.coerceAtLeast(1L),
                        timestampMs = System.currentTimeMillis(),
                        outputContainer = OutputContainer.MP4,
                        outputMimeType = "video/mp4",
                        outputMode = OutputMode.COMPRESS_VIDEO,
                        disableSplitCompare = true,
                        durationMs = (totalDurSec * 1000f).toLong(),
                        outputBitrateKbps = outBitrateKbps,
                        outputAudioKbps = if (hasAudio) aBitrateKbps else 0,
                        rfUsed = crf
                    )
                )
            }
            onProgress(SlideshowProgress(1f, "Done", (totalElapsedMs / 1000L).toInt(), 0))
            SlideshowOutput(
                uri = savedUri,
                fileName = finalName,
                sizeBytes = outBytes,
                durationSec = totalDurSec
            )
        } finally {
            stagedFrames.forEach { runCatching { it.delete() } }
            stagedMusicFiles.forEach { runCatching { it.delete() } }
            runCatching { tempOut.delete() }
        }
    }

    private fun copySafeExifTags(srcUri: Uri, dstFile: File) {
        runCatching {
            val tags = listOf(
                ExifInterface.TAG_DATETIME,
                "DateTimeOriginal",
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                "FNumber",
                "ExposureTime",
                "ISOSpeedRatings",
                ExifInterface.TAG_FOCAL_LENGTH,
                "Artist",
                "Copyright"
            )
            val values = mutableMapOf<String, String>()
            context.contentResolver.openInputStream(srcUri)?.use { inp ->
                val srcExif = ExifInterface(inp)
                for (t in tags) {
                    val v = srcExif.getAttribute(t)
                    if (!v.isNullOrBlank()) values[t] = v
                }
            }
            if (values.isNotEmpty()) {
                val dstExif = ExifInterface(dstFile.absolutePath)
                values.forEach { (k, v) -> dstExif.setAttribute(k, v) }
                dstExif.saveAttributes()
            }
        }
    }

    private fun encodeToTargetKb(
        bitmap: Bitmap,
        fmt: Bitmap.CompressFormat,
        targetKb: Int
    ): ByteArray {
        val targetBytes = targetKb.coerceIn(15, 20000) * 1024
        var current = bitmap
        var bestBytes: ByteArray = ByteArray(0)
        var ownedTemp = false

        try {
            repeat(4) {
                var low = 15
                var high = 95
                val baos = ByteArrayOutputStream()
                repeat(7) {
                    val mid = (low + high) / 2
                    baos.reset()
                    current.compress(fmt, mid, baos)
                    val len = baos.size()
                    if (bestBytes.isEmpty() || (len <= targetBytes && len > bestBytes.size) || (bestBytes.size > targetBytes && len < bestBytes.size)) {
                        bestBytes = baos.toByteArray()
                    }
                    val (nextLow, nextHigh, _) = chooseTargetKbStep(len / 1024, targetKb, low, high)
                    low = nextLow
                    high = nextHigh
                    if (low > high) return@repeat
                }
                if (bestBytes.size <= targetBytes || current.width < 320 || current.height < 320) {
                    return bestBytes
                }
                val nextW = (current.width * 0.82f).roundToInt().coerceAtLeast(160)
                val nextH = (current.height * 0.82f).roundToInt().coerceAtLeast(160)
                val shrunk = Bitmap.createScaledBitmap(current, nextW, nextH, true)
                if (ownedTemp && current !== bitmap) current.recycle()
                current = shrunk
                ownedTemp = true
            }
            return bestBytes
        } finally {
            if (ownedTemp && current !== bitmap) current.recycle()
        }
    }

    private fun drawWatermark(
        canvasBmp: Bitmap,
        text: String,
        font: WatermarkFont,
        logo: Bitmap?,
        normX: Float,
        normY: Float,
        opacity: Float,
        wmScale: Float = 1.0f
    ) {
        val canvas = Canvas(canvasBmp)
        val alphaInt = (opacity.coerceIn(0.15f, 1f) * 255).toInt()
        val safeScale = wmScale.coerceIn(0.4f, 2.2f)
        val hasText = text.isNotBlank()

        var scaledLogo: Bitmap? = null
        var logoW = 0
        var logoH = 0
        if (logo != null) {
            val targetMax = (minOf(canvasBmp.width, canvasBmp.height) * 0.16f * safeScale).coerceAtLeast(36f)
            val s = minOf(targetMax / logo.width.coerceAtLeast(1), targetMax / logo.height.coerceAtLeast(1))
            logoW = (logo.width * s).roundToInt().coerceAtLeast(16)
            logoH = (logo.height * s).roundToInt().coerceAtLeast(16)
            scaledLogo = Bitmap.createScaledBitmap(logo, logoW, logoH, true)
        }

        val textPaint: Paint?
        var textW = 0f
        var textH = 0f
        var pad = 0f
        var fm: Paint.FontMetrics? = null
        if (hasText) {
            val typeface = when (font) {
                WatermarkFont.MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                WatermarkFont.CLASSIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                WatermarkFont.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                WatermarkFont.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                WatermarkFont.PERSIAN -> runCatching {
                    ResourcesCompat.getFont(context, R.font.vazirmatn_bold)
                }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
            val textSize = (minOf(canvasBmp.width, canvasBmp.height) * 0.042f * safeScale).coerceIn(18f, 160f)
            textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = alphaInt
                this.textSize = textSize
                this.typeface = typeface
                setShadowLayer(textSize * 0.14f, 2f, 2f, android.graphics.Color.argb((alphaInt * 0.7f).toInt(), 0, 0, 0))
            }
            textW = textPaint.measureText(text)
            fm = textPaint.fontMetrics
            textH = fm.descent - fm.ascent
            pad = textSize * 0.36f
        } else {
            textPaint = null
        }

        val gap = if (scaledLogo != null && hasText) pad * 0.8f else 0f
        val contentW = logoW + gap + (if (hasText) textW + pad * 2f else 0f)
        val contentH = maxOf(logoH.toFloat(), if (hasText) textH + pad * 1.4f else 0f)

        val left = ((canvasBmp.width - contentW) * normX.coerceIn(0.02f, 0.98f)).coerceAtLeast(8f)
        val top = ((canvasBmp.height - contentH) * normY.coerceIn(0.02f, 0.98f)).coerceAtLeast(8f)

        var cursorX = left
        if (scaledLogo != null) {
            val ly = top + (contentH - logoH) / 2f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }
            canvas.drawBitmap(scaledLogo, cursorX, ly, p)
            scaledLogo.recycle()
            cursorX += logoW + gap
        }

        if (hasText && textPaint != null && fm != null) {
            val boxW = textW + pad * 2f
            val boxH = textH + pad * 1.4f
            val by = top + (contentH - boxH) / 2f
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb((alphaInt * 0.38f).toInt(), 0, 0, 0)
            }
            canvas.drawRoundRect(cursorX, by, cursorX + boxW, by + boxH, pad * 0.6f, pad * 0.6f, bg)
            canvas.drawText(text, cursorX + pad, by + pad * 0.7f - fm.ascent, textPaint)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun querySize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    companion object {
        fun computeResizedDimensions(
            srcW: Int,
            srcH: Int,
            preset: ImageResizePreset,
            customW: Int? = null,
            customH: Int? = null
        ): Pair<Int, Int> {
            val w = srcW.coerceAtLeast(1)
            val h = srcH.coerceAtLeast(1)
            return when (preset) {
                ImageResizePreset.ORIGINAL -> w to h
                ImageResizePreset.HALF -> ((w * 0.5f).roundToInt().coerceAtLeast(16)) to ((h * 0.5f).roundToInt().coerceAtLeast(16))
                ImageResizePreset.P1920, ImageResizePreset.P1280, ImageResizePreset.P800 -> {
                    val maxEdge = preset.maxEdgePx ?: return w to h
                    val curMax = maxOf(w, h)
                    if (curMax <= maxEdge) return w to h
                    val scale = maxEdge.toFloat() / curMax
                    (w * scale).roundToInt().coerceAtLeast(16) to (h * scale).roundToInt().coerceAtLeast(16)
                }
                ImageResizePreset.CUSTOM -> {
                    val tw = customW?.takeIf { it >= 16 }
                    val th = customH?.takeIf { it >= 16 }
                    when {
                        tw != null && th != null -> tw to th
                        tw != null -> tw to (tw * (h.toFloat() / w)).roundToInt().coerceAtLeast(16)
                        th != null -> (th * (w.toFloat() / h)).roundToInt().coerceAtLeast(16) to th
                        else -> w to h
                    }
                }
            }
        }

        fun chooseTargetKbStep(currentKb: Int, targetKb: Int, lowQ: Int, highQ: Int): Triple<Int, Int, Int> {
            val mid = (lowQ + highQ) / 2
            return if (currentKb > targetKb) {
                Triple(lowQ, mid - 1, mid)
            } else {
                Triple(mid + 1, highQ, mid)
            }
        }

        fun estimateImageOutputBytes(
            srcBytes: Long,
            srcW: Int,
            srcH: Int,
            format: ImageOutputFormat,
            quality: Int,
            targetKb: Int?,
            resizePreset: ImageResizePreset,
            customW: Int?,
            customH: Int?,
            aspectCrop: AspectCropPreset,
            freeformCrop: FreeformCropRect,
            useFreeform: Boolean
        ): Long {
            if (targetKb != null && format != ImageOutputFormat.PNG) {
                return (targetKb.coerceIn(15, 20000) * 1024L)
            }
            val safeW = srcW.coerceAtLeast(100)
            val safeH = srcH.coerceAtLeast(100)
            val cropArea = when {
                useFreeform && freeformCrop.isActive -> {
                    (freeformCrop.widthFraction * freeformCrop.heightFraction).coerceIn(0.05f, 1f)
                }
                !useFreeform && aspectCrop != AspectCropPreset.NONE && aspectCrop.ratio != null -> {
                    val curR = safeW.toFloat() / safeH.toFloat()
                    val r = aspectCrop.ratio
                    if (curR > r) (r / curR).coerceIn(0.15f, 1f) else (curR / r).coerceIn(0.15f, 1f)
                }
                else -> 1f
            }
            val croppedW = (safeW * kotlin.math.sqrt(cropArea.toDouble())).roundToInt().coerceAtLeast(16)
            val croppedH = (safeH * kotlin.math.sqrt(cropArea.toDouble())).roundToInt().coerceAtLeast(16)
            val (outW, outH) = computeResizedDimensions(croppedW, croppedH, resizePreset, customW, customH)
            val outPixels = outW.toDouble() * outH.toDouble()
            val srcPixels = safeW.toDouble() * safeH.toDouble()
            val pixelRatio = (outPixels / srcPixels).coerceIn(0.04, 1.5)

            val safeSrc = srcBytes.coerceAtLeast(4 * 1024L).toDouble()
            return when (format) {
                ImageOutputFormat.PNG -> {
                    (outPixels * 1.15).toLong().coerceAtLeast(8 * 1024L)
                }
                ImageOutputFormat.JPG -> {
                    val qFactor = 0.08 + 0.92 * (quality.coerceIn(10, 100) / 100.0).pow(1.6)
                    val raw = safeSrc * pixelRatio * qFactor * 1.05
                    raw.toLong().coerceIn(4 * 1024L, (safeSrc * 1.6).toLong().coerceAtLeast(32 * 1024L))
                }
                ImageOutputFormat.WEBP -> {
                    val qFactor = 0.08 + 0.92 * (quality.coerceIn(10, 100) / 100.0).pow(1.6)
                    val raw = safeSrc * pixelRatio * qFactor * 0.72
                    raw.toLong().coerceIn(3 * 1024L, (safeSrc * 1.3).toLong().coerceAtLeast(24 * 1024L))
                }
            }
        }

        fun estimateSlideshowOutputBytes(
            photoCount: Int,
            secondsPerPhoto: Float,
            aspectPreset: AspectCropPreset,
            hasMusic: Boolean,
            matchAudioDuration: Boolean = false,
            totalAudioDurationSec: Float = 0f,
            compression: SlideshowCompressionOptions = SlideshowCompressionOptions(),
            visualStyle: AudioVisualStyle = AudioVisualStyle.STATIC_COVER
        ): Long {
            val n = photoCount.coerceAtLeast(1)
            val totalSec = if (matchAudioDuration && hasMusic && totalAudioDurationSec > 1.2f) {
                totalAudioDurationSec.toDouble()
            } else {
                (n * secondsPerPhoto.coerceIn(1.2f, 15f)).toDouble()
            }
            val resScale = when {
                !compression.enabled -> 1.0
                compression.maxShortSide <= 480 -> 0.55
                compression.maxShortSide >= 1080 -> 1.75
                else -> 1.0
            }
            val crfVal = if (compression.enabled) compression.crf.coerceIn(18, 34) else 25
            val crfScale = 2.0.pow((25 - crfVal) / 6.0).coerceIn(0.35, 2.2)
            val codecScale = if (compression.enabled && compression.codec == VideoCodec.H265) 0.72 else 1.0
            val styleBaseKbps = when (visualStyle) {
                AudioVisualStyle.STATIC_COVER -> if (n == 1) 140.0 else 360.0
                AudioVisualStyle.KEN_BURNS_ZOOM -> 760.0
                AudioVisualStyle.LIVE_WAVEFORM -> 520.0
            }
            val aspectScale = if (aspectPreset == AspectCropPreset.R1_1) 1.08 else 1.0
            val videoKbps = (styleBaseKbps * aspectScale * resScale * crfScale * codecScale).coerceIn(80.0, 4500.0)
            val audioKbps = if (hasMusic) {
                (if (compression.enabled) compression.audioBitrateKbps else 128).toDouble()
            } else 0.0
            return (((videoKbps + audioKbps) * 1000.0 / 8.0) * totalSec * 1.04)
                .toLong()
                .coerceAtLeast(64 * 1024L)
        }
    }
}
