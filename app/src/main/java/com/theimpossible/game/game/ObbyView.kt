package com.theimpossible.game.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Choreographer
import android.view.View
import com.theimpossible.game.model.GameCharacter
import com.theimpossible.game.model.LevelBlueprint
import com.theimpossible.game.model.Levels
import kotlin.math.abs
import kotlin.math.sin

class ObbyView(
    context: Context,
    private val character: GameCharacter,
    private val blueprint: LevelBlueprint,
    private val onHud: (String) -> Unit,
    private val onFinished: (collected: Long) -> Unit,
    private val onNeedMoney: () -> Unit,
) : View(context), Choreographer.FrameCallback {

    private data class LivePlatform(
        val specIndex: Int,
        val rect: RectF,
        val originX: Float,
        val moveRange: Float,
        val moveSpeed: Float,
        val disappear: Boolean,
        var phase: Float,
        var visible: Boolean = true,
        var hideTimer: Float = 0f,
    )

    private data class LiveCoin(
        val x: Float,
        val y: Float,
        val value: Long,
        var taken: Boolean = false,
    )

    private data class LiveSpike(
        val rect: RectF,
        val originX: Float,
        val moveRange: Float,
        val moveSpeed: Float,
        var phase: Float,
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 36f
        isFakeBoldText = true
    }

    private val platforms = blueprint.platforms.mapIndexed { index, spec ->
        LivePlatform(
            specIndex = index,
            rect = RectF(spec.x, spec.y, spec.x + spec.w, spec.y + spec.h),
            originX = spec.x,
            moveRange = spec.moveRange,
            moveSpeed = spec.moveSpeed,
            disappear = spec.disappear,
            phase = index * 0.7f,
        )
    }.toMutableList()

    private val coins = blueprint.coins.map { LiveCoin(it.x, it.y, it.value) }.toMutableList()
    private val spikes = blueprint.spikes.map {
        LiveSpike(
            rect = RectF(it.x, it.y, it.x + it.w, it.y + 32f),
            originX = it.x,
            moveRange = it.moveRange,
            moveSpeed = it.moveSpeed,
            phase = it.x,
        )
    }

    private var playerX = blueprint.spawnX
    private var playerY = blueprint.spawnY
    private var velX = 0f
    private var velY = 0f
    private var onGround = false
    private var facingRight = true
    private var runPhase = 0f
    private var collected = 0L
    private var spawnX = blueprint.spawnX
    private var spawnY = blueprint.spawnY
    private var cameraX = 0f
    private var lastFrameNs = 0L
    private var running = false
    private var finished = false
    private var standingPlatform: LivePlatform? = null
    private var needMoneyFlash = 0f

    var moveLeft = false
    var moveRight = false
    var jumpQueued = false

    fun collectedMoney(): Long = collected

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

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNs == 0L) 0.016f else ((frameTimeNanos - lastFrameNs) / 1_000_000_000f).coerceIn(0.008f, 0.033f)
        lastFrameNs = frameTimeNanos
        update(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun update(dt: Float) {
        if (finished) return
        updatePlatforms(dt)
        updateSpikes(dt)

        val accel = 1800f
        val maxSpeed = when (blueprint.difficulty) {
            com.theimpossible.game.model.Difficulty.EASY -> 340f
            com.theimpossible.game.model.Difficulty.MEDIUM -> 360f
            com.theimpossible.game.model.Difficulty.HARD -> 380f
            com.theimpossible.game.model.Difficulty.IMPOSSIBLE -> 400f
        }
        velX = when {
            moveLeft && !moveRight -> (velX - accel * dt).coerceAtLeast(-maxSpeed)
            moveRight && !moveLeft -> (velX + accel * dt).coerceAtMost(maxSpeed)
            else -> velX * (1f - 10f * dt).coerceAtLeast(0f)
        }
        if (abs(velX) > 20f) {
            facingRight = velX > 0f
            runPhase += dt * 12f
        }

        if (jumpQueued && onGround) {
            velY = -920f
            onGround = false
            standingPlatform = null
        }
        jumpQueued = false

        velY += 2400f * dt
        playerX += velX * dt
        playerY += velY * dt

        standingPlatform?.let { platform ->
            if (platform.moveRange > 0f) {
                val dx = sin((platform.phase).toDouble()).toFloat() * platform.moveRange
                val prev = sin((platform.phase - platform.moveSpeed * dt).toDouble()).toFloat() * platform.moveRange
                playerX += dx - prev
            }
        }

        collidePlatforms()
        collectCoins()
        hitSpikes()
        touchCheckpoints()
        touchGoal()

        if (playerY > blueprint.worldHeight + 80f) {
            respawn()
        }

        playerX = playerX.coerceIn(24f, blueprint.worldWidth - 24f)
        val viewW = width.toFloat().coerceAtLeast(1f)
        cameraX = (playerX - viewW * 0.35f).coerceIn(0f, (blueprint.worldWidth - viewW).coerceAtLeast(0f))
        if (needMoneyFlash > 0f) needMoneyFlash -= dt

        onHud(
            "${blueprint.difficulty.displayName}  Money ${Levels.formatAmount(collected)} / ${Levels.formatAmount(blueprint.difficulty.moneyGoal)}",
        )
    }

    private fun updatePlatforms(dt: Float) {
        platforms.forEach { platform ->
            if (platform.moveRange > 0f) {
                platform.phase += platform.moveSpeed * dt
                val dx = sin(platform.phase.toDouble()).toFloat() * platform.moveRange
                val w = platform.rect.width()
                platform.rect.left = platform.originX + dx
                platform.rect.right = platform.rect.left + w
            }
            if (platform.disappear) {
                platform.hideTimer += dt
                val cycle = platform.hideTimer % 2.4f
                platform.visible = cycle < 1.6f
            }
        }
    }

    private fun updateSpikes(dt: Float) {
        spikes.forEach { spike ->
            if (spike.moveRange > 0f) {
                spike.phase += spike.moveSpeed * dt
                val dx = sin(spike.phase.toDouble()).toFloat() * spike.moveRange
                val w = spike.rect.width()
                spike.rect.left = spike.originX + dx
                spike.rect.right = spike.rect.left + w
            }
        }
    }

    private fun playerRect(): RectF = RectF(playerX - 16f, playerY - 58f, playerX + 16f, playerY)

    private fun collidePlatforms() {
        onGround = false
        standingPlatform = null
        val body = playerRect()
        platforms.forEach { platform ->
            if (!platform.visible) return@forEach
            val p = platform.rect
            if (RectF.intersects(body, p)) {
                val overlapBottom = body.bottom - p.top
                val overlapTop = p.bottom - body.top
                val overlapLeft = body.right - p.left
                val overlapRight = p.right - body.left
                val minOverlap = minOf(overlapBottom, overlapTop, overlapLeft, overlapRight)
                when (minOverlap) {
                    overlapBottom -> if (velY >= 0f) {
                        playerY = p.top
                        velY = 0f
                        onGround = true
                        standingPlatform = platform
                    }
                    overlapTop -> if (velY < 0f) {
                        playerY = p.bottom + 58f
                        velY = 0f
                    }
                    overlapLeft -> playerX = p.left - 16f
                    else -> playerX = p.right + 16f
                }
            }
        }
    }

    private fun collectCoins() {
        coins.forEach { coin ->
            val dx = coin.x - playerX
            val dy = coin.y - (playerY - 28f)
            if (!coin.taken && dx * dx + dy * dy < 72f * 72f) {
                coin.taken = true
                collected += coin.value
            }
        }
    }

    private fun hitSpikes() {
        val body = playerRect()
        spikes.forEach { spike ->
            if (RectF.intersects(body, spike.rect)) {
                respawn()
            }
        }
    }

    private fun touchCheckpoints() {
        blueprint.checkpoints.forEach { (cx, cy) ->
            if (abs(playerX - cx) < 40f && abs(playerY - cy) < 110f) {
                spawnX = cx
                spawnY = cy
            }
        }
    }

    private fun touchGoal() {
        if (abs(playerX - blueprint.goalX) < 48f && abs(playerY - blueprint.goalY) < 120f) {
            if (collected >= blueprint.difficulty.moneyGoal) {
                finished = true
                onFinished(collected)
            } else if (needMoneyFlash <= 0f) {
                needMoneyFlash = 1.6f
                onNeedMoney()
            }
        }
    }

    private fun respawn() {
        playerX = spawnX
        playerY = spawnY
        velX = 0f
        velY = 0f
        standingPlatform = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val skyTop = 0xFF6EC6FF.toInt()
        canvas.drawColor(skyTop)
        paint.color = 0xFFB8E986.toInt()
        canvas.drawRect(0f, height * 0.78f, width.toFloat(), height.toFloat(), paint)

        canvas.save()
        val scale = height / blueprint.worldHeight
        canvas.scale(scale, scale)
        canvas.translate(-cameraX, 0f)

        platforms.forEach { platform ->
            if (!platform.visible) return@forEach
            paint.color = if (platform.disappear) 0xFFE0A100.toInt() else 0xFF3E8E41.toInt()
            canvas.drawRoundRect(platform.rect, 10f, 10f, paint)
            paint.color = 0xFF2F6B32.toInt()
            canvas.drawRect(platform.rect.left, platform.rect.top, platform.rect.right, platform.rect.top + 8f, paint)
        }

        spikes.forEach { spike ->
            paint.color = 0xFFD32F2F.toInt()
            val path = Path()
            var x = spike.rect.left
            while (x < spike.rect.right) {
                path.moveTo(x, spike.rect.bottom)
                path.lineTo(x + 10f, spike.rect.top)
                path.lineTo(x + 20f, spike.rect.bottom)
                x += 20f
            }
            canvas.drawPath(path, paint)
        }

        coins.forEach { coin ->
            if (coin.taken) return@forEach
            paint.color = 0xFFFFD54F.toInt()
            canvas.drawCircle(coin.x, coin.y, 14f, paint)
            paint.color = 0xFFFFA000.toInt()
            canvas.drawCircle(coin.x, coin.y, 8f, paint)
        }

        blueprint.checkpoints.forEach { (cx, cy) ->
            val reached = spawnX >= cx - 1f
            paint.color = if (reached) 0xFF43A047.toInt() else 0xFF90A4AE.toInt()
            canvas.drawRect(cx - 4f, cy - 70f, cx + 4f, cy + 8f, paint)
            val flag = Path()
            flag.moveTo(cx + 4f, cy - 70f)
            flag.lineTo(cx + 34f, cy - 56f)
            flag.lineTo(cx + 4f, cy - 42f)
            flag.close()
            canvas.drawPath(flag, paint)
        }

        drawCheckMark(canvas, blueprint.goalX, blueprint.goalY - 20f, collected >= blueprint.difficulty.moneyGoal)

        CharacterDrawer.draw(canvas, character, playerX, playerY, 1f, facingRight, runPhase)
        canvas.restore()

        if (needMoneyFlash > 0f) {
            textPaint.color = 0xFFFFF176.toInt()
            canvas.drawText("Collect all the money first!", 40f, 80f, textPaint)
        }
    }

    private fun drawCheckMark(canvas: Canvas, x: Float, y: Float, ready: Boolean) {
        paint.color = if (ready) 0xFF2E7D32.toInt() else 0xFF607D8B.toInt()
        canvas.drawCircle(x, y, 28f, paint)
        paint.color = 0xFFFFFFFF.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        val path = Path()
        path.moveTo(x - 12f, y)
        path.lineTo(x - 3f, y + 10f)
        path.lineTo(x + 14f, y - 12f)
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
    }
}
