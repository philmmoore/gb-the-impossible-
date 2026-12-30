package com.theimpossible.game

import com.theimpossible.game.model.CharacterId
import com.theimpossible.game.model.Characters
import com.theimpossible.game.model.Difficulty
import com.theimpossible.game.model.GameProgress
import com.theimpossible.game.model.Levels
import com.theimpossible.game.model.ProgressRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRulesTest {
    @Test
    fun girlsWearPinkAndGlassesAndEveryoneHasBrownHair() {
        val girls = Characters.girls().map { it.displayName }.toSet()
        val boys = Characters.boys().map { it.displayName }.toSet()
        assertEquals(setOf("Grace", "Charlotte", "Lindsay", "Jew"), girls)
        assertEquals(setOf("Bob", "Harry", "Joseph"), boys)
        Characters.girls().forEach { girl ->
            assertTrue(girl.hasGlasses)
            assertEquals(Characters.PINK_CLOTHES, girl.shirtColor)
        }
        Characters.boys().forEach { boy ->
            assertFalse(boy.hasGlasses)
        }
        assertEquals(0xFF6B3A2A.toInt(), Characters.BROWN_HAIR)
        assertEquals(7, Characters.all.size)
    }

    @Test
    fun levelGoalsMatchDictatedMoneyAndSpeed() {
        assertEquals(1_000L, Difficulty.EASY.moneyGoal)
        assertEquals(1_000L, Difficulty.EASY.speedGoal)
        assertEquals(50_000L, Difficulty.MEDIUM.moneyGoal)
        assertEquals(50_000L, Difficulty.MEDIUM.speedGoal)
        assertEquals(100_000L, Difficulty.HARD.moneyGoal)
        assertEquals(100_000L, Difficulty.HARD.speedGoal)
        assertEquals("1K", Levels.formatAmount(1_000L))
        assertEquals("50K", Levels.formatAmount(50_000L))
        assertEquals("100K", Levels.formatAmount(100_000L))
    }

    @Test
    fun everyObbyPaysExactlyItsMoneyGoal() {
        Difficulty.entries.forEach { difficulty ->
            val blueprint = Levels.blueprint(difficulty)
            assertEquals(difficulty.moneyGoal, blueprint.coinTotal)
            assertTrue(blueprint.platforms.isNotEmpty())
            assertTrue(blueprint.checkpoints.isNotEmpty())
            blueprint.coins.forEach { coin ->
                val nearPlatform = blueprint.platforms.any { platform ->
                    coin.x in platform.x..(platform.x + platform.w) &&
                        coin.y in (platform.y - 90f)..platform.y
                }
                assertTrue("$difficulty coin at ${coin.x},${coin.y} should sit above a platform", nearPlatform)
            }
        }
    }

    @Test
    fun levelsUnlockInOrderAndFreePlayOpensAfterImpossible() {
        var progress = GameProgress(selectedCharacter = CharacterId.GRACE)
        assertTrue(progress.isUnlocked(Difficulty.EASY))
        assertFalse(progress.isUnlocked(Difficulty.MEDIUM))
        assertFalse(progress.freePlayUnlocked)

        progress = progress.completeObby(Difficulty.EASY, 1_000L)
        assertFalse(progress.isUnlocked(Difficulty.MEDIUM))
        progress = progress.completeTreadmill(Difficulty.EASY)
        assertTrue(progress.isUnlocked(Difficulty.MEDIUM))

        progress = progress.completeObby(Difficulty.MEDIUM, 50_000L)
            .completeTreadmill(Difficulty.MEDIUM)
            .completeObby(Difficulty.HARD, 100_000L)
            .completeTreadmill(Difficulty.HARD)
        assertTrue(progress.isUnlocked(Difficulty.IMPOSSIBLE))
        assertFalse(progress.freePlayUnlocked)

        progress = progress.completeObby(Difficulty.IMPOSSIBLE, 1_000_000L)
            .completeTreadmill(Difficulty.IMPOSSIBLE)
        assertTrue(progress.freePlayUnlocked)
        assertTrue(ProgressRules.canEnterObby(progress, Difficulty.EASY, freePlay = true))
        assertEquals(1_151_000L, progress.bankedMoney)
    }

    @Test
    fun lockedLevelsCannotBeSkipped() {
        val progress = GameProgress()
        val afterSkip = progress.completeObby(Difficulty.HARD, 100_000L)
        assertFalse(Difficulty.HARD in afterSkip.completedObbies)
        assertFalse(ProgressRules.canEnterTreadmill(progress, Difficulty.MEDIUM, freePlay = false))
    }
}
