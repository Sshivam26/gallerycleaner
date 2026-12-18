package dev.swish.cleaner.ui

import android.content.ContentUris
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import dev.swish.cleaner.model.MediaItem
import kotlin.random.Random

/** Real photo via Coil, or generated artwork when there is no uri. */
@Composable
fun MediaImage(item: MediaItem, modifier: Modifier = Modifier) {
    val uri = item.uri
    if (uri == null) {
        DemoArt(seed = item.seed, modifier = modifier)
        return
    }
    // Coil decodes with BitmapFactory, which cannot read RAW files (DNG etc.). When it fails,
    // fall back to the system thumbnail, which for RAW is the preview JPEG embedded in the file.
    var useThumbnail by remember(uri) { mutableStateOf(false) }
    if (useThumbnail) {
        SystemThumbnail(uri, item.name, modifier)
    } else {
        AsyncImage(
            model = uri,
            contentDescription = item.name,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            onError = { useThumbnail = true },
        )
    }
}

@Composable
private fun SystemThumbnail(uri: Uri, name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val thumb by produceState<Result<Bitmap>?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(1080, 1440), null)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Thumbnails.getThumbnail(
                        context.contentResolver,
                        ContentUris.parseId(uri),
                        MediaStore.Images.Thumbnails.MINI_KIND,
                        null,
                    ) ?: error("no thumbnail")
                }
            }
        }
    }
    val result = thumb
    val bitmap = result?.getOrNull()
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (result != null) {
            // Both decoders failed: show a quiet placeholder rather than an empty card.
            Icon(
                Icons.Rounded.BrokenImage,
                contentDescription = "Preview unavailable",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

private class Blob(val x: Float, val y: Float, val radius: Float, val color: Color)

/** Soft, colourful generative "photo" so the prototype looks good with zero assets. */
@Composable
fun DemoArt(seed: Int, modifier: Modifier = Modifier) {
    val spec = remember(seed) {
        val r = Random(seed)
        val hue = r.nextFloat() * 360f
        val top = Color.hsv(hue, 0.55f, 0.95f)
        val bottom = Color.hsv((hue + 40f + r.nextFloat() * 60f) % 360f, 0.7f, 0.55f)
        val blobs = List(4) {
            Blob(
                x = r.nextFloat(),
                y = r.nextFloat(),
                radius = 0.35f + r.nextFloat() * 0.5f,
                color = Color.hsv((hue + r.nextFloat() * 160f) % 360f, 0.6f, 1f),
            )
        }
        Triple(top, bottom, blobs)
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(spec.first, spec.second)))
        spec.third.forEach { b ->
            val center = Offset(size.width * b.x, size.height * b.y)
            val radius = size.minDimension * b.radius
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(b.color.copy(alpha = 0.75f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}
