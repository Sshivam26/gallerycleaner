package dev.swish.cleaner.ui

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.swish.cleaner.SwipeUiState
import dev.swish.cleaner.model.SortMode
import dev.swish.cleaner.model.SwipeAction
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwipeScreen(
    state: SwipeUiState,
    onSwipe: (SwipeAction) -> Unit,
    onUndo: () -> Unit,
    onSort: (SortMode) -> Unit,
    onOpenReview: () -> Unit,
    onHome: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val top = state.queue.firstOrNull()
    // A fresh drag state per top card; after an undo the card flies back in from where it left.
    val drag = remember(top?.id) { CardDrag.entering(state.enterFrom) }

    fun commit(action: SwipeAction) {
        if (top == null) return
        scope.launch {
            if (drag.flingOut(action)) onSwipe(action)
        }
    }

    // Surface (not a bare Box) so Text defaults to the readable on-background colour.
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            when {
                state.loading -> LoadingIndicator(Modifier.align(Alignment.Center))

                state.scopeTotal == 0 -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Nothing to clean here", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onHome) { Text("Back home") }
                }

                top == null -> DoneContent(state, onOpenReview, onHome)

                else -> Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Header(state, onHome, onSort, onOpenReview)
                    ProgressHeader(state)
                    SwipeStack(
                        queue = state.queue,
                        drag = drag,
                        onSwipe = onSwipe,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                    )
                    ActionBar(
                        canUndo = state.canUndo,
                        onDelete = { commit(SwipeAction.Delete) },
                        onUndo = onUndo,
                        onMove = { commit(SwipeAction.Move) },
                        onKeep = { commit(SwipeAction.Keep) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(
    state: SwipeUiState,
    onHome: () -> Unit,
    onSort: (SortMode) -> Unit,
    onOpenReview: () -> Unit,
) {
    var sortMenu by remember { mutableStateOf(false) }
    val pileCount = state.pile.size
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onHome) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(Modifier.weight(1f).padding(start = 4.dp)) {
            Text(state.scope.title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(
                "${state.queue.size} left · ${state.sort.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { sortMenu = true }) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Sort order")
            }
            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                SortMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.label) },
                        onClick = {
                            onSort(mode)
                            sortMenu = false
                        },
                        trailingIcon = {
                            if (mode == state.sort) Icon(Icons.Rounded.Check, contentDescription = null)
                        },
                    )
                }
            }
        }
        IconButton(onClick = onOpenReview) {
            BadgedBox(badge = { if (pileCount > 0) Badge { Text(pileCount.toString()) } }) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Review pile")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressHeader(state: SwipeUiState) {
    val target = if (state.scopeTotal == 0) 0f else state.reviewed.toFloat() / state.scopeTotal
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "progress",
    )
    Column(Modifier.padding(horizontal = 24.dp)) {
        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(
            "${state.reviewed} of ${state.scopeTotal} reviewed",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionBar(
    canUndo: Boolean,
    onDelete: () -> Unit,
    onUndo: () -> Unit,
    onMove: () -> Unit,
    onKeep: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onDelete,
            modifier = Modifier.size(width = 84.dp, height = 68.dp),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = scheme.errorContainer,
                contentColor = scheme.onErrorContainer,
            ),
        ) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", modifier = Modifier.size(28.dp)) }

        IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(52.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
        }

        FilledTonalIconButton(
            onClick = onMove,
            modifier = Modifier.size(width = 68.dp, height = 68.dp),
            shapes = IconButtonDefaults.shapes(),
        ) { Icon(Icons.Rounded.FolderOpen, contentDescription = "Move", modifier = Modifier.size(26.dp)) }

        FilledIconButton(
            onClick = onKeep,
            modifier = Modifier.size(width = 84.dp, height = 68.dp),
            shapes = IconButtonDefaults.shapes(),
        ) { Icon(Icons.Rounded.Favorite, contentDescription = "Keep", modifier = Modifier.size(28.dp)) }
    }
}

/** Shown when the queue is empty: a pop-in check and a counting-up "space to free" number. */
@Composable
private fun DoneContent(
    state: SwipeUiState,
    onOpenReview: () -> Unit,
    onHome: () -> Unit,
) {
    val context = LocalContext.current
    val pileBytes = state.pileBytes
    val badgeScale = remember { Animatable(0f) }
    val counter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(pileBytes) {
        counter.animateTo(pileBytes.toFloat(), tween(durationMillis = 1000))
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.graphicsLayer {
                scaleX = badgeScale.value
                scaleY = badgeScale.value
            },
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.padding(28.dp).size(48.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text("All caught up", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            "${state.keptCount} kept · ${state.movedCount} to move · ${state.deletedCount} to delete",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Text(
            Formatter.formatShortFileSize(context, counter.value.toLong()),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "ready to free up",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(40.dp))
        if (state.pile.isNotEmpty()) {
            AnimatedContent(
                targetState = state.pile.size,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "pile-count",
            ) { n ->
                Button(onClick = onOpenReview, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Review $n in pile")
                }
            }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Back home")
            }
        } else {
            Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Back home")
            }
        }
    }
}
