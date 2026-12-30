package com.theimpossible.game.model

import android.content.Context

class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): GameProgress {
        val character = runCatching {
            CharacterId.valueOf(prefs.getString(KEY_CHARACTER, CharacterId.LINDSAY.name)!!)
        }.getOrDefault(CharacterId.LINDSAY)
        return GameProgress(
            selectedCharacter = character,
            completedObbies = readDifficulties(KEY_OBBIES),
            completedTreadmills = readDifficulties(KEY_TREADMILLS),
            bankedMoney = prefs.getLong(KEY_MONEY, 0L),
        )
    }

    fun save(progress: GameProgress) {
        prefs.edit()
            .putString(KEY_CHARACTER, progress.selectedCharacter.name)
            .putStringSet(KEY_OBBIES, progress.completedObbies.map { it.name }.toSet())
            .putStringSet(KEY_TREADMILLS, progress.completedTreadmills.map { it.name }.toSet())
            .putLong(KEY_MONEY, progress.bankedMoney)
            .apply()
    }

    private fun readDifficulties(key: String): Set<Difficulty> {
        return prefs.getStringSet(key, emptySet()).orEmpty().mapNotNull { name ->
            runCatching { Difficulty.valueOf(name) }.getOrNull()
        }.toSet()
    }

    companion object {
        private const val PREFS = "the_impossible_progress"
        private const val KEY_CHARACTER = "character"
        private const val KEY_OBBIES = "obbies"
        private const val KEY_TREADMILLS = "treadmills"
        private const val KEY_MONEY = "money"
    }
}
