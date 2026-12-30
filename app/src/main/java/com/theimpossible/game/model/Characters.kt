package com.theimpossible.game.model

enum class CharacterId {
    LINDSAY,
    JEW,
    BOB,
    GRACE,
    CHARLOTTE,
    HARRY,
    JOSEPH,
}

data class GameCharacter(
    val id: CharacterId,
    val displayName: String,
    val isGirl: Boolean,
    val shirtColor: Int,
) {
    val hasGlasses: Boolean get() = isGirl
}

object Characters {
    const val BROWN_HAIR: Int = 0xFF6B3A2A.toInt()
    const val PINK_CLOTHES: Int = 0xFFFF6FB5.toInt()
    const val SKIN: Int = 0xFFF6C7A1.toInt()

    val all: List<GameCharacter> = listOf(
        GameCharacter(CharacterId.LINDSAY, "Lindsay", isGirl = true, shirtColor = PINK_CLOTHES),
        GameCharacter(CharacterId.JEW, "Jew", isGirl = true, shirtColor = PINK_CLOTHES),
        GameCharacter(CharacterId.BOB, "Bob", isGirl = false, shirtColor = 0xFF3D7EFF.toInt()),
        GameCharacter(CharacterId.GRACE, "Grace", isGirl = true, shirtColor = PINK_CLOTHES),
        GameCharacter(CharacterId.CHARLOTTE, "Charlotte", isGirl = true, shirtColor = PINK_CLOTHES),
        GameCharacter(CharacterId.HARRY, "Harry", isGirl = false, shirtColor = 0xFF2ECC71.toInt()),
        GameCharacter(CharacterId.JOSEPH, "Joseph", isGirl = false, shirtColor = 0xFFFF9F1C.toInt()),
    )

    fun byId(id: CharacterId): GameCharacter = all.first { it.id == id }

    fun girls(): List<GameCharacter> = all.filter { it.isGirl }

    fun boys(): List<GameCharacter> = all.filter { !it.isGirl }
}
