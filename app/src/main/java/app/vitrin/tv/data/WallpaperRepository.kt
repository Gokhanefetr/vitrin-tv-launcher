package app.vitrin.tv.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.media.ExifInterface
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class WallpaperFile(
    val file: File,
    val path: String,
    val name: String,
    val lastModified: Long
)

class WallpaperRepository(context: Context) {

    private val appContext = context.applicationContext

    suspend fun scanWallpapers(): List<WallpaperFile> = withContext(Dispatchers.IO) {
        val primaryDir = ensureWallpaperDir() ?: return@withContext emptyList()
        val legacyDir = primaryDir.parentFile
            ?.let { File(it, LEGACY_WALLPAPER_DIR_NAME) }
            ?.takeIf { it.isDirectory && it.absolutePath != primaryDir.absolutePath }

        val seenPaths = HashSet<String>()
        val collected = ArrayList<WallpaperFile>()

        listOfNotNull(primaryDir, legacyDir).forEach { dir ->
            val files = dir.listFiles() ?: return@forEach
            for (file in files) {
                if (!file.isFile ||
                    file.name.startsWith(".") ||
                    file.length() <= 0L ||
                    file.extension.lowercase(Locale.ROOT) !in SUPPORTED_EXTENSIONS
                ) {
                    continue
                }
                val path = file.absolutePath
                if (seenPaths.add(path)) {
                    collected.add(
                        WallpaperFile(
                            file = file,
                            path = path,
                            name = file.name,
                            lastModified = file.lastModified()
                        )
                    )
                }
            }
        }

        collected.sortWith(
            compareBy<WallpaperFile> { it.name.lowercase(Locale.ROOT) }
                .thenBy { it.path }
        )
        collected
    }

    suspend fun decodeWallpaper(entry: WallpaperFile): WallpaperImage? = withContext(Dispatchers.IO) {
        val file = entry.file
        if (!file.isFile || !file.canRead() || file.length() <= 0L) return@withContext null
        val path = entry.path
        val lastModified = entry.lastModified

        var decoded: Bitmap? = null
        var oriented: Bitmap? = null
        try {
            val (targetW, targetH) = resolveTargetSize()

            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, bounds)
            val rawWidth = bounds.outWidth
            val rawHeight = bounds.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

            val orientation = readExifOrientation(path)
            val rotated90or270 = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE

            val effectiveW = if (rotated90or270) rawHeight else rawWidth
            val effectiveH = if (rotated90or270) rawWidth else rawHeight
            val sampleSize = calculateInSampleSize(effectiveW, effectiveH, targetW, targetH)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decoded = BitmapFactory.decodeFile(path, decodeOpts) ?: return@withContext null
            oriented = applyExifOrientationIfNeeded(decoded, orientation)
            if (oriented !== decoded) {
                decoded = null
            }

            // Bake center-crop + 55% black scrim + top/bottom readability gradient once into an opaque RGB_565 bitmap
            val baked = bakeWallpaperBitmap(oriented, targetW, targetH)
            oriented.recycle()
            oriented = null

            baked.prepareToDraw()

            WallpaperImage(
                path = path,
                lastModified = lastModified,
                bitmap = baked.asImageBitmap()
            )
        } catch (_: Throwable) {
            oriented?.let { if (!it.isRecycled) it.recycle() }
            decoded?.let { if (!it.isRecycled) it.recycle() }
            null
        }
    }

    private fun resolveTargetSize(): Pair<Int, Int> {
        val dm = appContext.resources.displayMetrics
        val rawW = dm.widthPixels
        val rawH = dm.heightPixels
        if (rawW <= 0 || rawH <= 0) return MAX_WIDTH to MAX_HEIGHT
        val landscapeW = maxOf(rawW, rawH).coerceIn(MIN_WIDTH, MAX_WIDTH)
        val landscapeH = minOf(rawW, rawH).coerceIn(MIN_HEIGHT, MAX_HEIGHT)
        return landscapeW to landscapeH
    }

    private fun bakeWallpaperBitmap(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val baked = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565)
        val canvas = Canvas(baked)

        // 1. Clean opaque backdrop for transparent PNG/WebP crests
        canvas.drawColor(BASE_BG_COLOR)

        // 2. Center-crop source photo onto exact screen size once (no runtime ContentScale)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val dstW = targetW.toFloat()
        val dstH = targetH.toFloat()
        val scale = maxOf(dstW / srcW, dstH / srcH)
        val dx = (dstW - srcW * scale) * 0.5f
        val dy = (dstH - srcH * scale) * 0.5f

        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(source, matrix, imagePaint)

        // 3. Bake ~55% black readability scrim
        canvas.drawColor(PHOTO_SCRIM_ARGB)

        // 4. Bake subtle top shadow + dark bottom gradient (dithered for smooth RGB_565)
        val gradientPaint = Paint(Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                dstH,
                GRADIENT_COLORS,
                GRADIENT_STOPS,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, dstW, dstH, gradientPaint)

        return baked
    }

    private fun ensureWallpaperDir(): File? {
        val dir = runCatching { appContext.getExternalFilesDir(WALLPAPER_DIR_NAME) }.getOrNull()
            ?: return null
        if (!dir.exists()) {
            runCatching { dir.mkdirs() }
        }
        return dir.takeIf { it.isDirectory }
    }

    private fun readExifOrientation(path: String): Int {
        return runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientationIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        val transformed = runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrNull() ?: return bitmap

        if (transformed !== bitmap) {
            bitmap.recycle()
        }
        return transformed
    }

    private fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Int {
        var sampleSize = 1
        while (
            ((rawWidth / (sampleSize * 2)) >= targetWidth && (rawHeight / (sampleSize * 2)) >= targetHeight) ||
            (rawWidth / sampleSize) > targetWidth * 2 ||
            (rawHeight / sampleSize) > targetHeight * 2
        ) {
            sampleSize *= 2
        }
        return sampleSize
    }

    companion object {
        const val WALLPAPER_DIR_NAME = "wallpapers"
        const val LEGACY_WALLPAPER_DIR_NAME = "duvar"
        private const val MIN_WIDTH = 640
        private const val MIN_HEIGHT = 360
        private const val MAX_WIDTH = 1920
        private const val MAX_HEIGHT = 1080
        private const val BASE_BG_COLOR = 0xFF090C11.toInt()
        private const val PHOTO_SCRIM_ARGB = 0x8C000000.toInt() // ~55% black
        private val GRADIENT_COLORS = intArrayOf(
            0x1F000000,          // 12% black at top
            0x00000000,          // transparent middle
            0xA6090C11.toInt(),  // 65% BackgroundBase
            0xF00E131B.toInt()   // 94% BackgroundBottom
        )
        private val GRADIENT_STOPS = floatArrayOf(0.0f, 0.45f, 0.76f, 1.0f)
        private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    }
}
