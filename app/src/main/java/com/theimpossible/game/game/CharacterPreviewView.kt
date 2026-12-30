package com.theimpossible.game.game

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.theimpossible.game.model.GameCharacter

class CharacterPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    var character: GameCharacter? = null
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val current = character ?: return
        val scale = (height / 90f).coerceAtLeast(1.2f)
        CharacterDrawer.draw(canvas, current, width / 2f, height * 0.72f, scale, true, 0f)
    }
}
