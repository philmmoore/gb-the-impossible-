package com.theimpossible.game.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.theimpossible.game.model.GameCharacter
import kotlin.random.Random

class CoinCatchView(
    context: Context,
    private val character: GameCharacter,
    private val onHud: (String) -> Unit,
) : View(context), Choreographer.FrameCallback {

    private data class Drop(var x: Float, var y: Float, var speed: Float)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val drops = mutableListOf<Drop>()
    private var playerX = 200f
    private var score = 0
    private var spawnTimer = 0f
    private var lastFrameNs = 0L
    private var running = false
    private var runPhase = 0f

    fun start() {
        if (running) return
        running = true
        lastFrameNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            playerX = event.x
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNs == 0L) 0.016f else ((frameTimeNanos - lastFrameNs) / 1_000_000_000f).coerceIn(0.008f, 0.033f)
        lastFrameNs = frameTimeNanos
        spawnTimer += dt
        if (spawnTimer > 0.45f && width > 0) {
            spawnTimer = 0f
            drops += Drop(Random.nextFloat() * width, -20f, 220f + Random.nextFloat() * 180f)
        }
        val iterator = drops.iterator()
        while (iterator.hasNext()) {
            val drop = iterator.next()
            drop.y += drop.speed * dt
            if (drop.y > height + 20f) {
                iterator.remove()
            } else if (drop.y > height - 110f && kotlin.math.abs(drop.x - playerX) < 42f) {
                iterator.remove()
                score += 1
            }
        }
        runPhase += dt * 8f
        onHud("Coin Catch  score $score")
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF102A43.toInt())
        paint.color = 0xFFFFD54F.toInt()
        drops.forEach { canvas.drawCircle(it.x, it.y, 16f, paint) }
        CharacterDrawer.draw(canvas, character, playerX, height - 36f, 1.6f, true, runPhase)
    }
}
