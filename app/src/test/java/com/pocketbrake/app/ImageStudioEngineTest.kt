package com.pocketbrake.app

import com.pocketbrake.app.engine.ImageStudioEngine
import com.pocketbrake.app.engine.MediaStoreOutputManager
import com.pocketbrake.app.model.AspectCropPreset
import com.pocketbrake.app.model.FreeformCropRect
import com.pocketbrake.app.model.ImageOutputFormat
import com.pocketbrake.app.model.ImageResizePreset
import com.pocketbrake.app.ui.i18n.AppStrings
import com.pocketbrake.app.ui.i18n.AppV3Extras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStudioEngineTest {

    @Test
    fun estimateImageOutputBytesRespectsFormatQualityCropAndTargetKb() {
        val srcBytes = 1_200_000L
        val jpg80 = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.JPG, quality = 80, targetKb = null,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(), useFreeform = false
        )
        val jpg40 = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.JPG, quality = 40, targetKb = null,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(), useFreeform = false
        )
        val webp80 = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.WEBP, quality = 80, targetKb = null,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(), useFreeform = false
        )
        val cropped = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.JPG, quality = 80, targetKb = null,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(0.25f, 0.25f, 0.75f, 0.75f), useFreeform = true
        )
        val target200 = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.JPG, quality = 80, targetKb = 200,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(), useFreeform = false
        )
        val pngEst = ImageStudioEngine.estimateImageOutputBytes(
            srcBytes = srcBytes, srcW = 1920, srcH = 1080,
            format = ImageOutputFormat.PNG, quality = 80, targetKb = 200,
            resizePreset = ImageResizePreset.ORIGINAL, customW = null, customH = null,
            aspectCrop = AspectCropPreset.NONE, freeformCrop = FreeformCropRect(), useFreeform = false
        )

        assertTrue("Expected lower JPG quality ($jpg40) < higher ($jpg80)", jpg40 < jpg80)
        assertTrue("Expected WebP ($webp80) < JPG ($jpg80)", webp80 < jpg80)
        assertTrue("Expected 50% crop ($cropped) < full ($jpg80)", cropped < jpg80)
        assertEquals(200 * 1024L, target200)
        assertTrue("Expected lossless PNG ($pngEst) > JPG 80 ($jpg80)", pngEst > jpg80)
    }

    @Test
    fun estimateSlideshowAndSequentialNamingAndDexSafety() {
        val noMusic = ImageStudioEngine.estimateSlideshowOutputBytes(5, 2.5f, AspectCropPreset.R16_9, false)
        val withMusic = ImageStudioEngine.estimateSlideshowOutputBytes(5, 2.5f, AspectCropPreset.R16_9, true)
        assertTrue(withMusic > noMusic)

        assertEquals("Sunset - minab compress 01", MediaStoreOutputManager.formatSequentialName("Sunset.jpg", 1, "compress"))
        assertEquals("Sunset - minab convert 02", MediaStoreOutputManager.formatSequentialName("Sunset - minab compress 01.jpg", 2, "convert"))
        assertEquals("Sunset - minab crop 03", MediaStoreOutputManager.formatSequentialName("Sunset minab 001.jpg", 3, "crop"))

        for (ctor in AppStrings::class.java.declaredConstructors) {
            assertTrue("AppStrings exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
        for (ctor in AppV3Extras::class.java.declaredConstructors) {
            assertTrue("AppV3Extras exceeded DEX ceiling: ${ctor.parameterCount}", ctor.parameterCount <= 245)
        }
    }
}
