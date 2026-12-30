package com.theimpossible.game.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.theimpossible.game.model.Characters
import com.theimpossible.game.model.GameCharacter

object CharacterDrawer {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0xFF222222.toInt()
    }

    fun draw(
        canvas: Canvas,
        character: GameCharacter,
        x: Float,
        y: Float,
        scale: Float = 1f,
        facingRight: Boolean = true,
        runPhase: Float = 0f,
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(if (facingRight) scale else -scale, scale)

        val bounce = kotlin.math.sin(runPhase.toDouble()).toFloat() * 2.2f
        canvas.translate(0f, bounce)

        // Legs
        fill.color = 0xFF3A2A28.toInt()
        val legSwing = kotlin.math.sin(runPhase.toDouble()).toFloat() * 8f
        canvas.drawRoundRect(RectF(-12f, 34f, -3f, 58f + legSwing * 0.15f), 4f, 4f, fill)
        canvas.drawRoundRect(RectF(3f, 34f, 12f, 58f - legSwing * 0.15f), 4f, 4f, fill)

        // Body / clothes
        fill.color = character.shirtColor
        if (character.isGirl) {
            canvas.drawRoundRect(RectF(-16f, 8f, 16f, 40f), 10f, 10f, fill)
            canvas.drawRoundRect(RectF(-20f, 28f, 20f, 44f), 8f, 8f, fill)
        } else {
            canvas.drawRoundRect(RectF(-15f, 10f, 15f, 40f), 8f, 8f, fill)
        }

        // Arms
        fill.color = Characters.SKIN
        canvas.drawRoundRect(RectF(-24f, 12f, -14f, 34f + legSwing * 0.2f), 5f, 5f, fill)
        canvas.drawRoundRect(RectF(14f, 12f, 24f, 34f - legSwing * 0.2f), 5f, 5f, fill)

        // Head
        canvas.drawCircle(0f, -8f, 16f, fill)

        // Brown hair
        fill.color = Characters.BROWN_HAIR
        canvas.drawCircle(0f, -14f, 16.5f, fill)
        canvas.drawRect(-16f, -14f, 16f, -4f, fill)
        if (character.isGirl) {
            canvas.drawRoundRect(RectF(-18f, -10f, -12f, 10f), 4f, 4f, fill)
            canvas.drawRoundRect(RectF(12f, -10f, 18f, 10f), 4f, 4f, fill)
        }

        // Face
        fill.color = Characters.SKIN
        canvas.drawCircle(0f, -6f, 13f, fill)

        // Eyes
        fill.color = 0xFF222222.toInt()
        canvas.drawCircle(-5f, -7f, 1.8f, fill)
        canvas.drawCircle(5f, -7f, 1.8f, fill)

        // Glasses for the girls
        if (character.hasGlasses) {
            stroke.color = 0xFF2B2B2B.toInt()
            stroke.strokeWidth = 2.2f
            canvas.drawCircle(-5.5f, -7f, 5.2f, stroke)
            canvas.drawCircle(5.5f, -7f, 5.2f, stroke)
            canvas.drawLine(-0.4f, -7f, 0.4f, -7f, stroke)
        }

        // Smile
        stroke.color = 0xFF8A4B3A.toInt()
        stroke.strokeWidth = 1.8f
        canvas.drawArc(RectF(-5f, -4f, 5f, 4f), 20f, 140f, false, stroke)

        canvas.restore()
    }
}
