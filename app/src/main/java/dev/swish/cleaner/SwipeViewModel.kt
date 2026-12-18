package dev.swish.cleaner

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.swish.cleaner.data.DemoData
import dev.swish.cleaner.data.MediaRepository
import dev.swish.cleaner.data.ProgressStore
import dev.swish.cleaner.model.HistoryEntry
import dev.swish.cleaner.model.MediaItem
import dev.swish.cleaner.model.Scope
import dev.swish.cleaner.model.SortMode
import dev.swish.cleaner.model.Stats
import dev.swish.cleaner.model.SwipeAction
import dev.swish.cleaner.model.sortedFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SwipeUiState(
    val started: Boolean = false,
    val loading: Boolean = false,
    val isDemo: Boolean = false,
    val sort: SortMode = SortMode.Newest,
    /** Every photo currently on the device (minus ones already deleted). */
    val all: List<MediaItem> = emptyList(),
    /** Every decision ever made, persisted so cleaning resumes across launches. */
    val decided: Map<Long, SwipeAction> = emptyMap(),
    val scope: Scope = Scope.All,
    val scopeTotal: Int = 0,
    /** Undecided photos in [scope]; the first one is the top card. */
    val queue: List<MediaItem> = emptyList(),
    /** This session's decisions, newest last: drives undo and the summary. */
    val history: List<HistoryEntry> = emptyList(),
    /** Set after an undo so the restored card flies back in from where it left. */
    val enterFrom: SwipeAction? = null,
    val stats: Stats = Stats(),
) {
    val reviewed: Int get() = scopeTotal - queue.size
    val remainingAll: Int by lazy { all.count { it.id !in decided } }
    val pile: List<MediaItem> by lazy { all.filter { decided[it.id] == SwipeAction.Delete } }
    val pileBytes: Long by lazy { pile.sumOf { it.sizeBytes } }
    val keptCount: Int get() = history.count { it.action == SwipeAction.Keep }
    val movedCount: Int get() = history.count { it.action == SwipeAction.Move }
    val deletedCount: Int get() = history.count { it.action == SwipeAction.Delete }
    val canUndo: Boolean get() = history.isNotEmpty()
}

class SwipeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MediaRepository(app)
    private val store = ProgressStore(app)
    private val _state = MutableStateFlow(SwipeUiState())
    val state: StateFlow<SwipeUiState> = _state.asStateFlow()

    init {
        // Persist decisions whenever they change (never while loading, never for demo data).
        viewModelScope.launch(Dispatchers.Default) {
            _state
                .map { Triple(it.started && !it.loading, it.isDemo, it.decided) }
                .distinctUntilChanged()
                .collectLatest { (ready, demo, decided) ->
                    if (ready && !demo) store.saveDecisions(decided)
                }
        }
    }

    fun start(demo: Boolean) {
        viewModelScope.launch {
            val sort = _state.value.sort
            _state.value = SwipeUiState(started = true, loading = true, isDemo = demo, sort = sort)
            val items: List<MediaItem>
            val decided: Map<Long, SwipeAction>
            val stats: Stats
            if (demo) {
                items = DemoData.items()
                decided = emptyMap()
                stats = DemoData.stats()
            } else {
                items = repo.loadImages()
                decided = withContext(Dispatchers.IO) { store.loadDecisions() }
                stats = store.loadStats()
            }
            _state.value = openScope(
                _state.value.copy(loading = false, all = items, decided = decided, stats = stats),
                Scope.All,
                sort,
            )
        }
    }

    /** Leave demo mode / forget the loaded gallery. */
    fun exit() {
        _state.value = SwipeUiState(sort = _state.value.sort)
    }

    /** Start (or resume) cleaning a part of the gallery. */
    fun open(scope: Scope, sort: SortMode? = null) {
        _state.value = openScope(_state.value, scope, sort ?: _state.value.sort)
    }

    private fun openScope(s: SwipeUiState, scope: Scope, sort: SortMode): SwipeUiState {
        val inScope = s.all.filter { scope.contains(it) }
        val remaining = inScope.filter { it.id !in s.decided }.sortedFor(sort)
        return s.copy(
            scope = scope,
            sort = sort,
            scopeTotal = inScope.size,
            queue = remaining,
            history = emptyList(),
            enterFrom = null,
        )
    }

    fun setSort(mode: SortMode) {
        val s = _state.value
        _state.value = s.copy(sort = mode, queue = s.queue.sortedFor(mode), enterFrom = null)
    }

    fun swipe(action: SwipeAction) {
        val s = _state.value
        val top = s.queue.firstOrNull() ?: return
        _state.value = s.copy(
            queue = s.queue.drop(1),
            decided = s.decided + (top.id to action),
            history = s.history + HistoryEntry(top, action),
            enterFrom = null,
        )
    }

    fun undo() {
        val s = _state.value
        val last = s.history.lastOrNull() ?: return
        _state.value = s.copy(
            queue = listOf(last.item) + s.queue,
            decided = s.decided - last.item.id,
            history = s.history.dropLast(1),
            enterFrom = last.action,
        )
    }

    /** Pull an item out of the review pile (turns the Delete into a Keep). */
    fun restoreFromPile(item: MediaItem) {
        val s = _state.value
        if (s.decided[item.id] != SwipeAction.Delete) return
        _state.value = s.copy(
            decided = s.decided + (item.id to SwipeAction.Keep),
            history = s.history.map {
                if (it.item.id == item.id && it.action == SwipeAction.Delete) it.copy(action = SwipeAction.Keep) else it
            },
        )
    }

    /** Called once the pile has really been deleted (or immediately for demo data). */
    fun commitDeleted() {
        val s = _state.value
        val gone = s.pile
        if (gone.isEmpty()) return
        val goneIds = gone.mapTo(HashSet()) { it.id }
        val stats = s.stats.copy(
            freedBytes = s.stats.freedBytes + s.pileBytes,
            cleanedCount = s.stats.cleanedCount + gone.size,
        )
        _state.value = s.copy(
            all = s.all.filterNot { it.id in goneIds },
            decided = s.decided - goneIds,
            history = s.history.filterNot { it.item.id in goneIds },
            scopeTotal = s.scopeTotal - gone.count { s.scope.contains(it) },
            stats = stats,
        )
        if (!s.isDemo) store.saveStats(stats)
    }

    fun trashIntentSender(): IntentSender? =
        repo.trashIntentSender(_state.value.pile.mapNotNull { it.uri })
}
