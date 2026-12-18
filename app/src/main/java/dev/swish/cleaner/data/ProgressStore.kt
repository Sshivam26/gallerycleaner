package dev.swish.cleaner.data

import android.content.Context
import dev.swish.cleaner.model.Stats
import dev.swish.cleaner.model.SwipeAction

/**
 * Remembers every decision (so cleaning resumes where you left off) and the lifetime totals.
 * Prototype storage: SharedPreferences. Room is the planned replacement.
 */
class ProgressStore(context: Context) {

    private val prefs = context.getSharedPreferences("swish_progress", Context.MODE_PRIVATE)

    fun loadDecisions(): Map<Long, SwipeAction> {
        val raw = prefs.getString(KEY_DECISIONS, null) ?: return emptyMap()
        val out = HashMap<Long, SwipeAction>()
        for (part in raw.split(',')) {
            val i = part.indexOf(':')
            if (i <= 0 || i >= part.length - 1) continue
            val id = part.substring(0, i).toLongOrNull() ?: continue
            val action = when (part[i + 1]) {
                'D' -> SwipeAction.Delete
                'K' -> SwipeAction.Keep
                'M' -> SwipeAction.Move
                else -> continue
            }
            out[id] = action
        }
        return out
    }

    fun saveDecisions(decided: Map<Long, SwipeAction>) {
        val raw = decided.entries.joinToString(",") { (id, action) ->
            val code = when (action) {
                SwipeAction.Delete -> 'D'
                SwipeAction.Keep -> 'K'
                SwipeAction.Move -> 'M'
            }
            "$id:$code"
        }
        prefs.edit().putString(KEY_DECISIONS, raw).apply()
    }

    fun loadStats() = Stats(
        freedBytes = prefs.getLong(KEY_FREED, 0L),
        cleanedCount = prefs.getInt(KEY_CLEANED, 0),
    )

    fun saveStats(stats: Stats) {
        prefs.edit()
            .putLong(KEY_FREED, stats.freedBytes)
            .putInt(KEY_CLEANED, stats.cleanedCount)
            .apply()
    }

    private companion object {
        const val KEY_DECISIONS = "decisions"
        const val KEY_FREED = "freed"
        const val KEY_CLEANED = "cleaned"
    }
}
