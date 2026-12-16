package dev.bunleng.tidyfilecleaner.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/** Decodes small previews of photos and videos with no extra libraries. Results are cached in memory. */
object Thumbnails {
    private val cache = object : LruCache<String, Bitmap>(((Runtime.getRuntime().maxMemory() / 1024) / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }
    private val gate = Semaphore(3)

    fun supports(kind: FileKind) = kind == FileKind.Photo || kind == FileKind.Video

    fun cached(path: String, px: Int): Bitmap? = cache.get("$path@$px")

    suspend fun load(path: String, kind: FileKind, px: Int): Bitmap? {
        cached(path, px)?.let { return it }
        return gate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching { if (kind == FileKind.Video) video(path, px) else photo(path, px) }.getOrNull()
                    ?.also { cache.put("$path@$px", it) }
            }
        }
    }

    private fun photo(path: String, px: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val degrees = when (runCatching { ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    private fun video(path: String, px: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) return ThumbnailUtils.createVideoThumbnail(File(path), Size(px, px), null)
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(path)
            val frame = retriever.getFrameAtTime(-1) ?: return null
            val scale = px.toFloat() / maxOf(frame.width, frame.height)
            if (scale >= 1f) return frame
            return Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt().coerceAtLeast(1), (frame.height * scale).toInt().coerceAtLeast(1), true)
        } finally {
            retriever.release()
        }
    }
}

/** The thumbnail for [path], or null while loading or for kinds without one. */
@Composable
fun rememberThumbnail(path: String?, kind: FileKind, px: Int): State<ImageBitmap?> =
    produceState(
        initialValue = if (path != null && Thumbnails.supports(kind)) Thumbnails.cached(path, px)?.asImageBitmap() else null,
        path, kind, px,
    ) {
        if (path != null && Thumbnails.supports(kind) && value == null) value = Thumbnails.load(path, kind, px)?.asImageBitmap()
    }
