package com.theimpossible.game.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Choreographer
import android.view.View
import com.theimpossible.game.model.Difficulty
import com.theimpossible.game.model.GameCharacter
import com.theimpossible.game.model.Levels

class TreadmillView(
    context: Context,
    private val character: GameCharacter,
    private val difficulty: Difficulty,
    private val onHud: (String) -> Unit,
    private val onFinished: () -> Unit,
) : View(context), Choreographer.FrameCallback {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 42f
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    private var speed = 0.0
    private var belt = 0f
    private var runPhase = 0f
    private var lastFrameNs = 0L
    private var runningLoop = false
    private var finished = false
    var holding = false

    fun start() {
        if (runningLoop) return
        runningLoop = true
        lastFrameNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        runningLoop = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!runningLoop) return
        val dt = if (lastFrameNs == 0L) 0.016 else ((frameTimeNanos - lastFrameNs) / 1_000_000_000.0).coerceIn(0.008, 0.033)
        lastFrameNs = frameTimeNanos
        update(dt.toFloat())
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun update(dt: Float) {
        if (finished) return
        val target = difficulty.speedGoal.toDouble()
        val accel = target / 11.0
        val decay = when (difficulty) {
            Difficulty.EASY -> target / 22.0
            Difficulty.MEDIUM -> target / 18.0
            Difficulty.HARD -> target / 15.0
            Difficulty.IMPOSSIBLE -> target / 12.0
        }
        speed = if (holding) {
            (speed + accel * dt).coerceAtMost(target * 1.02)
        } else {
            (speed - decay * dt).coerceAtLeast(0.0)
        }
        val pace = (speed / target).toFloat().coerceIn(0f, 1.2f)
        belt += dt * (80f + pace * 420f)
        runPhase += dt * (4f + pace * 16f)
        onHud("${difficulty.displayName} treadmill  ${Levels.formatAmount(speed.toLong())} / ${Levels.formatAmount(difficulty.speedGoal)}")
        if (speed >= target) {
            finished = true
            onFinished()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF1B2430.toInt())
        val cx = width / 2f
        val ground = height * 0.72f

        paint.color = 0xFF455A64.toInt()
        canvas.drawRoundRect(RectF(cx - 220f, ground - 20f, cx + 220f, ground + 70f), 18f, 18f, paint)
        paint.color = 0xFF263238.toInt()
        canvas.drawRoundRect(RectF(cx - 200f, ground - 8f, cx + 200f, ground + 28f), 10f, 10f, paint)

        paint.color = 0xFF90A4AE.toInt()
        var stripe = (belt % 40f) - 40f
        while (stripe < 400f) {
            canvas.drawRect(cx - 200f + stripe, ground - 4f, cx - 188f + stripe, ground + 24f, paint)
            stripe += 40f
        }

        paint.color = 0xFF37474F.toInt()
        canvas.drawRect(cx + 150f, ground - 150f, cx + 178f, ground, paint)
        canvas.drawRoundRect(RectF(cx + 90f, ground - 190f, cx + 210f, ground - 140f), 12f, 12f, paint)

        val scale = (height / 720f) * 2.1f
        CharacterDrawer.draw(canvas, character, cx - 10f, ground - 8f, scale, true, runPhase)

        val target = difficulty.speedGoal.toDouble()
        val progress = (speed / target).toFloat().coerceIn(0f, 1f)
        paint.color = 0xFF263238.toInt()
        canvas.drawRoundRect(RectF(80f, 48f, width - 80f, 84f), 16f, 16f, paint)
        paint.color = 0xFF66BB6A.toInt()
        canvas.drawRoundRect(RectF(80f, 48f, 80f + (width - 160f) * progress, 84f), 16f, 16f, paint)

        canvas.drawText(
            "Speed ${Levels.formatAmount(speed.toLong())} / ${Levels.formatAmount(difficulty.speedGoal)}",
            cx,
            140f,
            textPaint,
        )
        textPaint.textSize = 30f
        canvas.drawText("Hold RUN to build speed", cx, height - 48f, textPaint)
        textPaint.textSize = 42f
    }
}
