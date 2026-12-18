package dev.swish.cleaner.data

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dev.swish.cleaner.model.MediaItem
import dev.swish.cleaner.model.Stats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Reads photos from MediaStore. Prototype scope: images only. */
class MediaRepository(private val context: Context) {

    suspend fun loadImages(): List<MediaItem> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        )
        val out = ArrayList<MediaItem>()
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val taken = c.getLong(takenCol).takeIf { it > 0 } ?: (c.getLong(addedCol) * 1000)
                out += MediaItem(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = c.getString(nameCol) ?: "Photo",
                    sizeBytes = c.getLong(sizeCol),
                    dateMillis = taken,
                    album = c.getString(bucketCol) ?: "Unknown",
                )
            }
        }
        out
    }

    /**
     * Android 11+: one system dialog that moves the whole batch to the system trash
     * (recoverable for ~30 days). Returns null on older versions.
     */
    fun trashIntentSender(uris: List<Uri>): IntentSender? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
            MediaStore.createTrashRequest(context.contentResolver, uris, true).intentSender
        } else {
            null
        }
}

/** Generated stand-in photos so the swipe experience can be tried without permissions. */
object DemoData {
    fun items(count: Int = 48): List<MediaItem> {
        val r = Random(42)
        val now = System.currentTimeMillis()
        val albums = listOf("Camera", "Screenshots", "WhatsApp Images", "Downloads")
        return List(count) { i ->
            MediaItem(
                id = i + 1L,
                uri = null,
                name = "IMG_%04d.jpg".format(i + 1),
                sizeBytes = r.nextInt(400, 9000) * 1024L,
                // Spread over ~4 months so the month library has several tiles.
                dateMillis = now - i * 86_400_000L * (1 + r.nextInt(5)),
                album = albums[r.nextInt(albums.size)],
                seed = 1000 + i * 37,
            )
        }
    }

    fun stats() = Stats()
}
