package dev.swish.cleaner.ui

import android.text.format.Formatter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.swish.cleaner.model.MediaItem
import dev.swish.cleaner.model.SwipeAction
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private const val OFFSCREEN = 6000f

/** What the current drag would do if released now, and how far along (0..1) it is. */
data class SwipeIntent(val action: SwipeAction, val progress: Float)

fun intentOf(x: Float, y: Float, thresholdX: Float, thresholdY: Float): SwipeIntent = when {
    y < 0f && -y > abs(x) -> SwipeIntent(SwipeAction.Move, (-y / thresholdY).coerceIn(0f, 1f))
    x < 0f -> SwipeIntent(SwipeAction.Delete, (-x / thresholdX).coerceIn(0f, 1f))
    else -> SwipeIntent(SwipeAction.Keep, (x / thresholdX).coerceIn(0f, 1f))
}

/**
 * Animatable drag offset of the top card. Hoisted so the action buttons, the gesture and the
 * cards behind it (which rise as the top card leaves) all share one source of truth.
 */
@Stable
class CardDrag(initialX: Float = 0f, initialY: Float = 0f) {
    val x = Animatable(initialX)
    val y = Animatable(initialY)

    /** Set by the stack so buttons can fling the card without knowing the layout. */
    var width = 0f
    var height = 0f

    /** True once a fling-out has started; ignores further input. */
    var busy = false
        private set

    val isEntering = initialX != 0f || initialY != 0f

    /** Spring back to centre (cancelled drag, or the undo "fly back in"). */
    suspend fun settle() = coroutineScope {
        val spec = spring<Float>(
            dampingRatio = if (isEntering) 0.8f else 0.62f,
            stiffness = Spring.StiffnessMedium,
        )
        launch { x.animateTo(0f, spec) }
        launch { y.animateTo(0f, spec) }
    }

    /** Fly off screen. Returns false if a fling was already running. */
    suspend fun flingOut(action: SwipeAction): Boolean {
        if (busy) return false
        busy = true
        coroutineScope {
            val spec = tween<Float>(durationMillis = 280, easing = FastOutLinearInEasing)
            when (action) {
                SwipeAction.Delete -> launch { x.animateTo(-width * 1.6f, spec) }
                SwipeAction.Keep -> launch { x.animateTo(width * 1.6f, spec) }
                SwipeAction.Move -> launch { y.animateTo(-height * 1.3f, spec) }
            }
        }
        return true
    }

    fun progress(thresholdX: Float, thresholdY: Float): Float =
        intentOf(x.value, y.value, thresholdX, thresholdY).progress

    companion object {
        /** A card that should fly back in from the side it was dismissed to. */
        fun entering(from: SwipeAction?): CardDrag = when (from) {
            SwipeAction.Delete -> CardDrag(initialX = -OFFSCREEN)
            SwipeAction.Keep -> CardDrag(initialX = OFFSCREEN)
            SwipeAction.Move -> CardDrag(initialY = -OFFSCREEN)
            null -> CardDrag()
        }
    }
}

/**
 * Stack of up to three cards, the top one draggable. Left = delete, right = keep, up = move.
 * Fling velocity or distance past a threshold commits the swipe. Cards behind are tilted so the
 * stack reads as a pile of photos, and straighten up as the top card is dragged away.
 */
@Composable
fun SwipeStack(
    queue: List<MediaItem>,
    drag: CardDrag,
    onSwipe: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val thresholdX = widthPx * 0.30f
        val thresholdY = heightPx * 0.20f

        SideEffect {
            drag.width = widthPx
            drag.height = heightPx
        }
        LaunchedEffect(drag) {
            if (drag.isEntering) drag.settle()
        }

        val visible = queue.take(3)
        // Draw back-to-front so the top card (index 0) is last.
        for (index in visible.indices.reversed()) {
            val item = visible[index]
            key(item.id) {
                StackCard(
                    item = item,
                    index = index,
                    drag = drag,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    thresholdX = thresholdX,
                    thresholdY = thresholdY,
                    onSwipe = onSwipe,
                )
            }
        }
    }
}

@Composable
private fun StackCard(
    item: MediaItem,
    index: Int,
    drag: CardDrag,
    widthPx: Float,
    heightPx: Float,
    thresholdX: Float,
    thresholdY: Float,
    onSwipe: (SwipeAction) -> Unit,
) {
    val isTop = index == 0
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val peek = with(LocalDensity.current) { 16.dp.toPx() }

    val gesture = if (isTop) {
        Modifier.pointerInput(drag) {
            val tracker = VelocityTracker()
            var crossed = false
            var ox = 0f
            var oy = 0f
            detectDragGestures(
                onDragStart = {
                    tracker.resetTracking()
                    crossed = false
                    ox = drag.x.value
                    oy = drag.y.value
                    scope.launch {
                        drag.x.stop()
                        drag.y.stop()
                    }
                },
                onDragEnd = {
                    val v = tracker.calculateVelocity()
                    val intent = intentOf(ox, oy, thresholdX, thresholdY)
                    val fling = 1500f
                    val action = when {
                        v.y < -fling && -v.y > abs(v.x) -> SwipeAction.Move
                        v.x < -fling -> SwipeAction.Delete
                        v.x > fling -> SwipeAction.Keep
                        intent.progress >= 1f -> intent.action
                        else -> null
                    }
                    scope.launch {
                        if (action == null) {
                            drag.settle()
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (drag.flingOut(action)) currentOnSwipe(action)
                        }
                    }
                },
                onDragCancel = { scope.launch { drag.settle() } },
                onDrag = { change, amount ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (!drag.busy) {
                        ox += amount.x
                        oy = (oy + amount.y).coerceAtMost(heightPx * 0.12f)
                        val nx = ox
                        val ny = oy
                        val reached = intentOf(nx, ny, thresholdX, thresholdY).progress >= 1f
                        if (reached && !crossed) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        crossed = reached
                        scope.launch {
                            drag.x.snapTo(nx)
                            drag.y.snapTo(ny)
                        }
                    }
                },
            )
        }
    } else {
        Modifier
    }

    val layer = Modifier.graphicsLayer {
        if (isTop) {
            translationX = drag.x.value
            translationY = drag.y.value
            rotationZ = (drag.x.value / widthPx * 14f).coerceIn(-18f, 18f)
        } else {
            // Cards behind straighten up and rise toward the front as the top card is dragged away.
            val depth = index - drag.progress(thresholdX, thresholdY)
            val s = 1f - 0.045f * depth
            scaleX = s
            scaleY = s
            translationY = depth * peek
        }
    }

    CardFace(
        item = item,
        isTop = isTop,
        intent = { intentOf(drag.x.value, drag.y.value, thresholdX, thresholdY) },
        modifier = Modifier
            .fillMaxSize()
            .then(gesture)
            .then(layer),
    )
}

@Composable
private fun CardFace(
    item: MediaItem,
    isTop: Boolean,
    intent: () -> SwipeIntent,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val deleteColor = scheme.error
    val keepColor = scheme.primary
    val moveColor = scheme.tertiary
    val context = LocalContext.current
    val caption = remember(item.id) {
        val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(item.dateMillis))
        "$date  ·  ${Formatter.formatShortFileSize(context, item.sizeBytes)}"
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            MediaImage(item, Modifier.fillMaxSize())

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Spacer(Modifier.height(20.dp))
                Text(
                    item.album,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            if (isTop) {
                // A soft wash in the colour of what will happen, growing with the drag.
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val i = intent()
                            val c = when (i.action) {
                                SwipeAction.Delete -> deleteColor
                                SwipeAction.Keep -> keepColor
                                SwipeAction.Move -> moveColor
                            }
                            drawRect(c.copy(alpha = i.progress * 0.32f))
                        },
                )
                Badge(Icons.Rounded.Delete, deleteColor, scheme.onError, SwipeAction.Delete, intent, Modifier.align(Alignment.Center))
                Badge(Icons.Rounded.Favorite, keepColor, scheme.onPrimary, SwipeAction.Keep, intent, Modifier.align(Alignment.Center))
                Badge(Icons.Rounded.FolderOpen, moveColor, scheme.onTertiary, SwipeAction.Move, intent, Modifier.align(Alignment.Center))
            }
        }
    }
}

/** Round icon that scales and fades in as the drag approaches the commit threshold. */
@Composable
private fun Badge(
    icon: ImageVector,
    container: Color,
    content: Color,
    action: SwipeAction,
    intent: () -> SwipeIntent,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.graphicsLayer {
            val i = intent()
            val strength = if (i.action == action) i.progress else 0f
            alpha = strength
            val s = 0.55f + 0.45f * strength
            scaleX = s
            scaleY = s
        },
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(26.dp).size(40.dp))
    }
}