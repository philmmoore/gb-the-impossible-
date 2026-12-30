package com.theimpossible.game.model

enum class Difficulty(
    val displayName: String,
    val moneyGoal: Long,
    val speedGoal: Long,
) {
    EASY("Easy", 1_000L, 1_000L),
    MEDIUM("Medium", 50_000L, 50_000L),
    HARD("Hard", 100_000L, 100_000L),
    IMPOSSIBLE("Impossible", 1_000_000L, 1_000_000L),
    ;

    fun next(): Difficulty? = entries.getOrNull(ordinal + 1)
}

data class PlatSpec(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 0f,
    val disappear: Boolean = false,
)

data class CoinSpec(
    val x: Float,
    val y: Float,
    val value: Long,
)

data class SpikeSpec(
    val x: Float,
    val y: Float,
    val w: Float,
    val moveRange: Float = 0f,
    val moveSpeed: Float = 0f,
)

data class LevelBlueprint(
    val difficulty: Difficulty,
    val worldWidth: Float,
    val worldHeight: Float,
    val spawnX: Float,
    val spawnY: Float,
    val platforms: List<PlatSpec>,
    val coins: List<CoinSpec>,
    val spikes: List<SpikeSpec>,
    val checkpoints: List<Pair<Float, Float>>,
    val goalX: Float,
    val goalY: Float,
) {
    val coinTotal: Long get() = coins.sumOf { it.value }
}

object Levels {
    const val WORLD_HEIGHT = 720f

    fun blueprint(difficulty: Difficulty): LevelBlueprint = when (difficulty) {
        Difficulty.EASY -> easy()
        Difficulty.MEDIUM -> medium()
        Difficulty.HARD -> hard()
        Difficulty.IMPOSSIBLE -> impossible()
    }

    fun formatAmount(amount: Long): String = when {
        amount >= 1_000_000L && amount % 1_000_000L == 0L -> "${amount / 1_000_000L}M"
        amount >= 1_000L && amount % 1_000L == 0L -> "${amount / 1_000L}K"
        amount >= 1_000_000L -> String.format("%.1fM", amount / 1_000_000.0)
        amount >= 1_000L -> String.format("%.1fK", amount / 1_000.0)
        else -> amount.toString()
    }

    private fun coinsOnPlatforms(platforms: List<PlatSpec>, total: Long, count: Int = 10): List<CoinSpec> {
        val hosts = platforms.filter { it.w >= 80f && it.y in 200f..680f }
        val spots = mutableListOf<Pair<Float, Float>>()
        hosts.forEach { platform ->
            val slots = maxOf(1, (platform.w / 150f).toInt())
            repeat(slots) { index ->
                val x = platform.x + (index + 1) * platform.w / (slots + 1)
                spots += x to (platform.y - 52f)
            }
        }
        require(spots.size >= count) { "Need at least $count coin spots, found ${spots.size}" }
        val each = total / count
        val remainder = total - each * count
        return (0 until count).map { i ->
            val spot = spots[(i * (spots.lastIndex)) / (count - 1)]
            val value = if (i == count - 1) each + remainder else each
            CoinSpec(spot.first, spot.second, value)
        }
    }

    private fun easy(): LevelBlueprint {
        val platforms = listOf(
            PlatSpec(0f, 620f, 520f, 100f),
            PlatSpec(620f, 620f, 280f, 100f),
            PlatSpec(1000f, 560f, 240f, 40f),
            PlatSpec(1340f, 620f, 360f, 100f),
            PlatSpec(1800f, 540f, 220f, 40f),
            PlatSpec(2120f, 620f, 480f, 100f),
            PlatSpec(0f, 0f, 40f, 720f),
        )
        return LevelBlueprint(
            difficulty = Difficulty.EASY,
            worldWidth = 2600f,
            worldHeight = WORLD_HEIGHT,
            spawnX = 80f,
            spawnY = 540f,
            platforms = platforms,
            coins = coinsOnPlatforms(platforms, Difficulty.EASY.moneyGoal),
            spikes = listOf(SpikeSpec(900f, 588f, 70f)),
            checkpoints = listOf(1400f to 540f),
            goalX = 2460f,
            goalY = 530f,
        )
    }

    private fun medium(): LevelBlueprint {
        val platforms = listOf(
            PlatSpec(0f, 620f, 360f, 100f),
            PlatSpec(460f, 560f, 180f, 36f, moveRange = 70f, moveSpeed = 1.4f),
            PlatSpec(760f, 500f, 160f, 36f),
            PlatSpec(1040f, 620f, 260f, 100f),
            PlatSpec(1420f, 540f, 150f, 36f, moveRange = 90f, moveSpeed = 1.8f),
            PlatSpec(1720f, 470f, 150f, 36f),
            PlatSpec(1980f, 620f, 220f, 100f),
            PlatSpec(2320f, 530f, 160f, 36f, moveRange = 80f, moveSpeed = 2.0f),
            PlatSpec(2620f, 620f, 420f, 100f),
            PlatSpec(0f, 0f, 40f, 720f),
        )
        return LevelBlueprint(
            difficulty = Difficulty.MEDIUM,
            worldWidth = 3040f,
            worldHeight = WORLD_HEIGHT,
            spawnX = 80f,
            spawnY = 540f,
            platforms = platforms,
            coins = coinsOnPlatforms(platforms, Difficulty.MEDIUM.moneyGoal),
            spikes = listOf(
                SpikeSpec(1040f, 588f, 80f),
                SpikeSpec(1980f, 588f, 90f, moveRange = 60f, moveSpeed = 1.6f),
            ),
            checkpoints = listOf(1100f to 540f, 2040f to 540f),
            goalX = 2900f,
            goalY = 530f,
        )
    }

    private fun hard(): LevelBlueprint {
        val platforms = listOf(
            PlatSpec(0f, 620f, 280f, 100f),
            PlatSpec(380f, 540f, 130f, 32f, moveRange = 80f, moveSpeed = 2.2f),
            PlatSpec(640f, 470f, 120f, 32f),
            PlatSpec(880f, 400f, 120f, 32f, moveRange = 70f, moveSpeed = 2.4f),
            PlatSpec(1140f, 620f, 200f, 100f),
            PlatSpec(1460f, 500f, 110f, 32f, disappear = true),
            PlatSpec(1700f, 430f, 110f, 32f, moveRange = 90f, moveSpeed = 2.6f),
            PlatSpec(1960f, 620f, 180f, 100f),
            PlatSpec(2260f, 500f, 110f, 32f),
            PlatSpec(2500f, 430f, 110f, 32f, disappear = true),
            PlatSpec(2740f, 540f, 120f, 32f, moveRange = 70f, moveSpeed = 2.8f),
            PlatSpec(3000f, 620f, 380f, 100f),
            PlatSpec(0f, 0f, 40f, 720f),
        )
        return LevelBlueprint(
            difficulty = Difficulty.HARD,
            worldWidth = 3380f,
            worldHeight = WORLD_HEIGHT,
            spawnX = 70f,
            spawnY = 540f,
            platforms = platforms,
            coins = coinsOnPlatforms(platforms, Difficulty.HARD.moneyGoal),
            spikes = listOf(
                SpikeSpec(1140f, 588f, 90f, moveRange = 50f, moveSpeed = 2.2f),
                SpikeSpec(1960f, 588f, 80f),
                SpikeSpec(3000f, 588f, 90f, moveRange = 80f, moveSpeed = 2.4f),
            ),
            checkpoints = listOf(1180f to 540f, 2000f to 540f),
            goalX = 3240f,
            goalY = 530f,
        )
    }

    private fun impossible(): LevelBlueprint {
        val platforms = listOf(
            PlatSpec(0f, 620f, 220f, 100f),
            PlatSpec(320f, 540f, 100f, 28f, moveRange = 70f, moveSpeed = 2.8f),
            PlatSpec(540f, 460f, 90f, 28f, disappear = true),
            PlatSpec(760f, 380f, 90f, 28f, moveRange = 80f, moveSpeed = 3.0f),
            PlatSpec(980f, 460f, 90f, 28f, disappear = true),
            PlatSpec(1200f, 620f, 150f, 100f),
            PlatSpec(1460f, 500f, 90f, 28f, moveRange = 90f, moveSpeed = 3.2f),
            PlatSpec(1700f, 400f, 90f, 28f),
            PlatSpec(1920f, 320f, 90f, 28f, disappear = true),
            PlatSpec(2140f, 420f, 90f, 28f, moveRange = 70f, moveSpeed = 3.4f),
            PlatSpec(2360f, 620f, 140f, 100f),
            PlatSpec(2620f, 500f, 90f, 28f, disappear = true),
            PlatSpec(2840f, 420f, 90f, 28f, moveRange = 80f, moveSpeed = 3.4f),
            PlatSpec(3080f, 500f, 90f, 28f),
            PlatSpec(3300f, 620f, 360f, 100f),
            PlatSpec(0f, 0f, 40f, 720f),
        )
        return LevelBlueprint(
            difficulty = Difficulty.IMPOSSIBLE,
            worldWidth = 3660f,
            worldHeight = WORLD_HEIGHT,
            spawnX = 60f,
            spawnY = 540f,
            platforms = platforms,
            coins = coinsOnPlatforms(platforms, Difficulty.IMPOSSIBLE.moneyGoal),
            spikes = listOf(
                SpikeSpec(1200f, 588f, 80f, moveRange = 40f, moveSpeed = 2.8f),
                SpikeSpec(2360f, 588f, 70f, moveRange = 40f, moveSpeed = 3.0f),
                SpikeSpec(3300f, 588f, 90f, moveRange = 90f, moveSpeed = 3.2f),
            ),
            checkpoints = listOf(1220f to 540f, 2380f to 540f),
            goalX = 3520f,
            goalY = 530f,
        )
    }
}
