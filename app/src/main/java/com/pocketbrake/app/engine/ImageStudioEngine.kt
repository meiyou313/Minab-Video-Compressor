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
import com.arthenica.ffmpegkit.ReturnCode
import com.pocketbrake.app.R
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageBatchResult
import com.pocketbrake.app.model.ImageOutputFormat
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.model.PickedImageInfo
import com.pocketbrake.app.model.WatermarkFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

class ImageStudioEngine(private val context: Context) {

    suspend fun inspectImage(uri: Uri): PickedImageInfo = withContext(Dispatchers.IO) {
        val name = queryDisplayName(uri) ?: "photo.jpg"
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
        onProgress: (Float, String) -> Unit
    ): ImageBatchResult = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val savedUris = mutableListOf<Uri>()
        var totalOrig = 0L
        var totalOut = 0L
        var firstOutUri: Uri? = null
        var firstOrigBytes = 0L
        var firstOutBytes = 0L

        val logoBmp = watermarkImageUri?.let { runCatching { decodeOrientedBitmap(it, 600) }.getOrNull() }
        val compressFmt = when (format) {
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
                onProgress(idx.toFloat() / images.size.coerceAtLeast(1), img.displayName)
                var working = decodeOrientedBitmap(img.uri, maxEdgeHint = 3200)
                val tempOut = File(context.cacheDir, "minab_img_out_${System.nanoTime()}.${format.ext}")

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
                    val (targetW, targetH) = computeResizedDimensions(working.width, working.height, resizePreset, customW, customH)
                    if (targetW != working.width || targetH != working.height) {
                        val scaled = Bitmap.createScaledBitmap(working, targetW, targetH, true)
                        if (scaled !== working) working.recycle()
                        working = scaled
                    }

                    // 3. Watermark (text or logo)
                    val trimmedText = watermarkText.trim()
                    if (trimmedText.isNotEmpty() || logoBmp != null) {
                        val mutable = working.copy(Bitmap.Config.ARGB_8888, true)
                        if (mutable !== working) working.recycle()
                        drawWatermark(mutable, trimmedText, watermarkFont, logoBmp, wmX, wmY, wmOpacity)
                        working = mutable
                    }

                    // 4. Encode (Android Bitmap.compress inherently strips all EXIF / GPS privacy tags!)
                    val encodedBytes = if (targetKb != null && format != ImageOutputFormat.PNG) {
                        encodeToTargetKb(working, compressFmt, targetKb)
                    } else {
                        val baos = ByteArrayOutputStream()
                        working.compress(compressFmt, quality.coerceIn(10, 100), baos)
                        baos.toByteArray()
                    }
                    tempOut.writeBytes(encodedBytes)

                    val savedUri = outputManager.saveCustomFile(
                        tempFile = tempOut,
                        displayNameBase = img.displayName,
                        ext = format.ext,
                        mimeType = format.mimeType,
                        targetDir = MediaStoreOutputManager.MediaTargetDir.PICTURES
                    )
                    savedUris.add(savedUri)
                    totalOrig += img.sizeBytes
                    totalOut += encodedBytes.size.toLong()
                    if (idx == 0) {
                        firstOutUri = savedUri
                        firstOrigBytes = img.sizeBytes
                        firstOutBytes = encodedBytes.size.toLong()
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
        ImageBatchResult(
            processedCount = savedUris.size,
            totalOriginalBytes = totalOrig,
            totalOutputBytes = totalOut,
            savedUris = savedUris,
            firstOriginalUri = images.firstOrNull()?.uri,
            firstOutputUri = firstOutUri,
            firstOriginalBytes = firstOrigBytes,
            firstOutputBytes = firstOutBytes,
            outputMimeType = format.mimeType
        )
    }

    suspend fun createSlideshowVideo(
        images: List<PickedImageInfo>,
        musicUri: Uri?,
        secondsPerPhoto: Float,
        aspectPreset: AspectCropPreset,
        crossfadeEnabled: Boolean,
        onProgress: (Float, String) -> Unit
    ): Uri = withContext(Dispatchers.IO) {
        val outputManager = MediaStoreOutputManager(context)
        val (outW, outH) = when (aspectPreset) {
            AspectCropPreset.R9_16 -> 720 to 1280
            AspectCropPreset.R1_1 -> 1080 to 1080
            else -> 1280 to 720
        }
        val stagedFrames = mutableListOf<File>()
        var stagedMusic: File? = null
        val tempOut = File(context.cacheDir, "minab_slide_${System.currentTimeMillis()}.mp4")

        try {
            images.forEachIndexed { idx, img ->
                onProgress((idx.toFloat() / images.size.coerceAtLeast(1)) * 0.35f, img.displayName)
                val bmp = decodeOrientedBitmap(img.uri, maxEdgeHint = maxOf(outW, outH))
                val frame = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(frame)
                canvas.drawColor(android.graphics.Color.BLACK)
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

            if (musicUri != null) {
                val mf = File(context.cacheDir, "minab_slide_bgm_${System.nanoTime()}.m4a")
                context.contentResolver.openInputStream(musicUri)?.use { inp ->
                    mf.outputStream().use { out -> inp.copyTo(out) }
                }
                if (mf.exists() && mf.length() > 0L) stagedMusic = mf
            }

            val dur = secondsPerPhoto.coerceIn(1.2f, 10f)
            val useXfade = crossfadeEnabled && stagedFrames.size >= 2 && dur >= 1.5f
            val xfadeDur = 0.5f

            val args = mutableListOf("-y")
            stagedFrames.forEach { f ->
                args.add("-loop")
                args.add("1")
                args.add("-t")
                args.add(String.format(Locale.US, "%.2f", dur))
                args.add("-i")
                args.add(f.absolutePath)
            }
            val musicIdx = if (stagedMusic != null) {
                args.add("-stream_loop")
                args.add("-1")
                args.add("-i")
                args.add(stagedMusic!!.absolutePath)
                stagedFrames.size
            } else {
                -1
            }

            val fc = buildString {
                for (i in stagedFrames.indices) {
                    append("[$i:v]fps=24,format=yuv420p,setsar=1[v$i];")
                }
                if (useXfade) {
                    var offset = dur - xfadeDur
                    var prev = "[v0]"
                    for (i in 1 until stagedFrames.size) {
                        val outLbl = if (i == stagedFrames.lastIndex) "[vout]" else "[vx$i]"
                        append("${prev}[v$i]xfade=transition=fade:duration=${String.format(Locale.US, "%.2f", xfadeDur)}:offset=${String.format(Locale.US, "%.2f", offset)}$outLbl")
                        if (i < stagedFrames.lastIndex) append(";")
                        prev = outLbl
                        offset += dur - xfadeDur
                    }
                } else {
                    for (i in stagedFrames.indices) append("[v$i]")
                    append("concat=n=${stagedFrames.size}:v=1:a=0[vout]")
                }
            }

            args.add("-filter_complex")
            args.add(fc)
            args.add("-map")
            args.add("[vout]")
            if (musicIdx >= 0) {
                args.add("-map")
                args.add("$musicIdx:a:0")
                args.add("-c:a")
                args.add("aac")
                args.add("-b:a")
                args.add("160k")
                args.add("-shortest")
            }
            args.add("-c:v")
            args.add("libx264")
            args.add("-crf")
            args.add("23")
            args.add("-preset")
            args.add("fast")
            args.add("-pix_fmt")
            args.add("yuv420p")
            args.add("-movflags")
            args.add("+faststart")
            args.add(tempOut.absolutePath)

            onProgress(0.55f, "Rendering slideshow...")
            val session = FFmpegKit.executeWithArguments(args.toTypedArray())
            if (!ReturnCode.isSuccess(session.returnCode)) {
                error("Slideshow render failed: ${session.allLogsAsString?.lines()?.takeLast(3)?.joinToString(" | ")}")
            }

            val savedUri = outputManager.saveCustomFile(
                tempFile = tempOut,
                displayNameBase = "Slideshow",
                ext = "mp4",
                mimeType = "video/mp4",
                targetDir = MediaStoreOutputManager.MediaTargetDir.MOVIES
            )
            onProgress(1f, "Done")
            savedUri
        } finally {
            stagedFrames.forEach { runCatching { it.delete() } }
            runCatching { stagedMusic?.delete() }
            runCatching { tempOut.delete() }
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
        opacity: Float
    ) {
        val canvas = Canvas(canvasBmp)
        val alphaInt = (opacity.coerceIn(0.15f, 1f) * 255).toInt()
        if (logo != null) {
            val targetMax = (minOf(canvasBmp.width, canvasBmp.height) * 0.18f).coerceAtLeast(48f)
            val s = minOf(targetMax / logo.width.coerceAtLeast(1), targetMax / logo.height.coerceAtLeast(1))
            val lw = (logo.width * s).roundToInt().coerceAtLeast(16)
            val lh = (logo.height * s).roundToInt().coerceAtLeast(16)
            val scaled = Bitmap.createScaledBitmap(logo, lw, lh, true)
            val px = ((canvasBmp.width - lw) * normX.coerceIn(0.02f, 0.98f))
            val py = ((canvasBmp.height - lh) * normY.coerceIn(0.02f, 0.98f))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }
            canvas.drawBitmap(scaled, px, py, p)
            scaled.recycle()
            return
        }

        val typeface = when (font) {
            WatermarkFont.MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            WatermarkFont.CLASSIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            WatermarkFont.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            WatermarkFont.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            WatermarkFont.PERSIAN -> runCatching {
                ResourcesCompat.getFont(context, R.font.vazirmatn_bold)
            }.getOrNull() ?: Typeface.DEFAULT_BOLD
        }
        val textSize = (minOf(canvasBmp.width, canvasBmp.height) * 0.045f).coerceIn(22f, 96f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            alpha = alphaInt
            this.textSize = textSize
            this.typeface = typeface
            setShadowLayer(textSize * 0.14f, 2f, 2f, android.graphics.Color.argb((alphaInt * 0.7f).toInt(), 0, 0, 0))
        }
        val tw = paint.measureText(text)
        val fm = paint.fontMetrics
        val th = fm.descent - fm.ascent
        val pad = textSize * 0.4f
        val boxW = tw + pad * 2f
        val boxH = th + pad * 1.4f
        val left = ((canvasBmp.width - boxW) * normX.coerceIn(0.02f, 0.98f)).coerceAtLeast(8f)
        val top = ((canvasBmp.height - boxH) * normY.coerceIn(0.02f, 0.98f)).coerceAtLeast(8f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb((alphaInt * 0.36f).toInt(), 0, 0, 0)
        }
        canvas.drawRoundRect(left, top, left + boxW, top + boxH, pad * 0.6f, pad * 0.6f, bg)
        canvas.drawText(text, left + pad, top + pad * 0.7f - fm.ascent, paint)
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
        /**
         * Pure JVM-testable dimension calculator for resize presets and custom WxH.
         */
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
    }
}
