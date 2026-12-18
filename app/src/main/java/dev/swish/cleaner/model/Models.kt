package dev.swish.cleaner.model

import android.net.Uri
import java.time.Instant
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** A photo on the device. A null [uri] draws generated artwork (used on the welcome screen). */
data class MediaItem(
    val id: Long,
    val uri: Uri?,
    val name: String,
    val sizeBytes: Long,
    val dateMillis: Long,
    val album: String,
    /** Seed for generated artwork when [uri] is null. */
    val seed: Int = id.toInt(),
    /** "2025-03", used to group the library by month. */
    val monthKey: String = monthKeyOf(dateMillis),
)

fun monthKeyOf(millis: Long): String {
    val z = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    return "%04d-%02d".format(z.year, z.monthValue)
}

fun monthLabel(key: String): String {
    val parts = key.split("-")
    val month = Month.of(parts[1].toInt()).getDisplayName(TextStyle.SHORT, Locale.getDefault())
    return "$month ${parts[0]}"
}

enum class SwipeAction { Delete, Keep, Move }

enum class SortMode(val label: String) {
    Newest("Newest first"),
    Oldest("Oldest first"),
    Largest("Largest first"),
    Random("Random"),
}

fun List<MediaItem>.sortedFor(mode: SortMode): List<MediaItem> = when (mode) {
    SortMode.Newest -> sortedByDescending { it.dateMillis }
    SortMode.Oldest -> sortedBy { it.dateMillis }
    SortMode.Largest -> sortedByDescending { it.sizeBytes }
    SortMode.Random -> shuffled()
}

/** One decision made in the current session (used for undo and the summary). */
data class HistoryEntry(
    val item: MediaItem,
    val action: SwipeAction,
)

/** What part of the gallery a cleaning session covers. */
sealed interface Scope {
    val title: String
    fun contains(item: MediaItem): Boolean

    data object All : Scope {
        override val title = "Everything"
        override fun contains(item: MediaItem) = true
    }

    data class ByMonth(val key: String) : Scope {
        override val title: String get() = monthLabel(key)
        override fun contains(item: MediaItem) = item.monthKey == key
    }

    data class ByAlbum(val name: String) : Scope {
        override val title: String get() = name
        override fun contains(item: MediaItem) = item.album == name
    }
}

/** A month or album shown as a tile in the library. */
data class GroupInfo(
    val scope: Scope,
    val title: String,
    val total: Int,
    val done: Int,
    val cover: MediaItem?,
) {
    val complete: Boolean get() = total > 0 && done >= total
    val progress: Float get() = if (total == 0) 0f else done.toFloat() / total
}

fun buildMonths(all: List<MediaItem>, decided: Map<Long, SwipeAction>): List<GroupInfo> =
    all.groupBy { it.monthKey }
        .map { (key, items) ->
            GroupInfo(
                scope = Scope.ByMonth(key),
                title = monthLabel(key),
                total = items.size,
                done = items.count { it.id in decided },
                cover = items.maxByOrNull { it.dateMillis },
            )
        }
        .sortedByDescending { (it.scope as Scope.ByMonth).key }

fun buildAlbums(all: List<MediaItem>, decided: Map<Long, SwipeAction>): List<GroupInfo> =
    all.groupBy { it.album }
        .map { (name, items) ->
            GroupInfo(
                scope = Scope.ByAlbum(name),
                title = name,
                total = items.size,
                done = items.count { it.id in decided },
                cover = items.maxByOrNull { it.dateMillis },
            )
        }
        .sortedByDescending { it.total }

/** Lifetime totals shown on the home screen. */
data class Stats(
    val freedBytes: Long = 0L,
    val cleanedCount: Int = 0,
)