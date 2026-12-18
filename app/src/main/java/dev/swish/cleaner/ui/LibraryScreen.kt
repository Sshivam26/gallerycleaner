package dev.swish.cleaner.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.swish.cleaner.SwipeUiState
import dev.swish.cleaner.model.Scope
import dev.swish.cleaner.model.buildAlbums
import dev.swish.cleaner.model.buildMonths

/** Months and albums as a checklist of tiles; finished ones get a check. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryScreen(
    state: SwipeUiState,
    tab: Int,
    onTab: (Int) -> Unit,
    contentPadding: PaddingValues,
    onOpen: (Scope) -> Unit,
) {
    val months = remember(state.all, state.decided) { buildMonths(state.all, state.decided) }
    val albums = remember(state.all, state.decided) { buildAlbums(state.all, state.decided) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        Text(
            "Library",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
        )
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToggleButton(checked = tab == 0, onCheckedChange = { onTab(0) }) { Text("Months") }
            ToggleButton(checked = tab == 1, onCheckedChange = { onTab(1) }) { Text("Albums") }
        }
        Crossfade(targetState = tab, label = "library-tab") { t ->
            val groups = if (t == 0) months else albums
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(groups, key = { "$t:${it.title}" }) { info ->
                    GroupTile(
                        info = info,
                        onClick = { onOpen(info.scope) },
                        modifier = Modifier.animateItem().aspectRatio(0.82f),
                    )
                }
            }
        }
    }
}
