package com.theimpossible.game.model

data class GameProgress(
    val selectedCharacter: CharacterId = CharacterId.LINDSAY,
    val completedObbies: Set<Difficulty> = emptySet(),
    val completedTreadmills: Set<Difficulty> = emptySet(),
    val bankedMoney: Long = 0L,
) {
    fun isLevelComplete(difficulty: Difficulty): Boolean =
        difficulty in completedObbies && difficulty in completedTreadmills

    fun isUnlocked(difficulty: Difficulty): Boolean {
        val previous = Difficulty.entries.getOrNull(difficulty.ordinal - 1) ?: return true
        return isLevelComplete(previous)
    }

    val freePlayUnlocked: Boolean
        get() = isLevelComplete(Difficulty.IMPOSSIBLE)

    fun withCharacter(id: CharacterId): GameProgress = copy(selectedCharacter = id)

    fun completeObby(difficulty: Difficulty, collected: Long): GameProgress {
        if (!isUnlocked(difficulty) && difficulty !in completedObbies) return this
        val already = difficulty in completedObbies
        return copy(
            completedObbies = completedObbies + difficulty,
            bankedMoney = if (already) bankedMoney else bankedMoney + collected,
        )
    }

    fun completeTreadmill(difficulty: Difficulty): GameProgress {
        if (!isUnlocked(difficulty) && difficulty !in completedTreadmills) return this
        return copy(completedTreadmills = completedTreadmills + difficulty)
    }
}

object ProgressRules {
    fun canEnterObby(progress: GameProgress, difficulty: Difficulty, freePlay: Boolean): Boolean {
        return if (freePlay) progress.freePlayUnlocked else progress.isUnlocked(difficulty)
    }

    fun canEnterTreadmill(progress: GameProgress, difficulty: Difficulty, freePlay: Boolean): Boolean {
        return if (freePlay) progress.freePlayUnlocked else progress.isUnlocked(difficulty)
    }

    fun nextGoalLabel(progress: GameProgress): String {
        val next = Difficulty.entries.firstOrNull { !progress.isLevelComplete(it) }
            ?: return "Free play unlocked"
        val money = Levels.formatAmount(next.moneyGoal)
        val speed = Levels.formatAmount(next.speedGoal)
        return when {
            next !in progress.completedObbies ->
                "${next.displayName}: collect $money and reach the check mark"
            else ->
                "${next.displayName}: run until $speed speed"
        }
    }
}
