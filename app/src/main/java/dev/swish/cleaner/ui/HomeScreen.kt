package dev.swish.cleaner.ui

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.swish.cleaner.SwipeUiState
import dev.swish.cleaner.model.MediaItem
import dev.swish.cleaner.model.Scope
import dev.swish.cleaner.model.SortMode
import dev.swish.cleaner.model.buildMonths

@Composable
fun HomeScreen(
    state: SwipeUiState,
    contentPadding: PaddingValues,
    onStart: (Scope, SortMode?) -> Unit,
    onOpenReview: () -> Unit,
    onExitDemo: () -> Unit,
) {
    val context = LocalContext.current
    val stats = state.stats
    val upNext = remember(state.all, state.decided) {
        state.all.firstOrNull { it.id !in state.decided }
    }
    val months = remember(state.all, state.decided) {
        buildMonths(state.all, state.decided).filter { !it.complete }.take(8)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().appear(0), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Swish", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        if (state.isDemo) "Demo photos" else "Gallery cleaner",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.isDemo) TextButton(onClick = onExitDemo) { Text("Exit demo") }
            }
        }

        item { HeroCard(state.remainingAll, upNext, Modifier.appear(60)) { onStart(Scope.All, null) } }

        item {
            Row(
                Modifier.fillMaxWidth().appear(120),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(Formatter.formatShortFileSize(context, stats.freedBytes), "Freed", Modifier.weight(1f))
                StatTile(stats.cleanedCount.toString(), "Deleted", Modifier.weight(1f))
                StatTile(state.pile.size.toString(), "In pile", Modifier.weight(1f), onClick = onOpenReview)
            }
        }

        item {
            Column(Modifier.appear(180)) {
                Text("Start with", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column {
                        ModeRow(Icons.Rounded.Shuffle, "Random mix", "Surprise me") { onStart(Scope.All, SortMode.Random) }
                        ModeRow(Icons.Rounded.Storage, "Biggest first", "Free the most space") { onStart(Scope.All, SortMode.Largest) }
                        ModeRow(Icons.Rounded.History, "Oldest first", "Start from the beginning") { onStart(Scope.All, SortMode.Oldest) }
                    }
                }
            }
        }

        if (months.isNotEmpty()) {
            item {
                Column(Modifier.appear(240)) {
                    Text("Unfinished months", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(months, key = { it.title }) { info ->
                            GroupTile(
                                info = info,
                                onClick = { onStart(info.scope, null) },
                                modifier = Modifier.size(width = 150.dp, height = 190.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    remaining: Int,
    upNext: MediaItem?,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    remaining.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (remaining == 0) "all sorted" else "photos to review",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onStart, modifier = Modifier.height(48.dp)) {
                    Text(if (remaining == 0) "Review again" else "Start swiping")
                }
            }
            if (upNext != null) {
                Spacer(Modifier.width(16.dp))
                Box(Modifier.size(width = 104.dp, height = 136.dp).clip(RoundedCornerShape(24.dp))) {
                    MediaImage(upNext, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            content = content,
        )
    }
}

@Composable
private fun ModeRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
