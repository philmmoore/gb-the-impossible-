package com.theimpossible.game

import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.theimpossible.game.game.CharacterPreviewView
import com.theimpossible.game.game.CoinCatchView
import com.theimpossible.game.game.ObbyView
import com.theimpossible.game.game.TreadmillView
import com.theimpossible.game.model.Characters
import com.theimpossible.game.model.Difficulty
import com.theimpossible.game.model.GameProgress
import com.theimpossible.game.model.Levels
import com.theimpossible.game.model.ProgressRules
import com.theimpossible.game.model.ProgressStore

class MainActivity : AppCompatActivity() {
    private lateinit var store: ProgressStore
    private lateinit var root: FrameLayout
    private var progress: GameProgress = GameProgress()
    private var activeStop: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ProgressStore(this)
        progress = store.load()
        root = FrameLayout(this).apply { setBackgroundColor(0xFF102033.toInt()) }
        setContentView(root)
        showTitle()
    }

    override fun onPause() {
        super.onPause()
        activeStop?.invoke()
    }

    private fun persist(next: GameProgress) {
        progress = next
        store.save(progress)
    }

    private fun setScreen(view: View, stop: (() -> Unit)? = null) {
        activeStop?.invoke()
        activeStop = stop
        root.removeAllViews()
        root.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    private fun showTitle() {
        val layout = verticalScreen()
        layout.addView(titleText("THE IMPOSSIBLE"))
        layout.addView(bodyText("Pick a character, run the obbies, collect the money, hit the check mark, and train on the running machine."))
        layout.addView(primaryButton("Play") { showCharacters() })
        setScreen(layout)
    }

    private fun showCharacters() {
        val layout = verticalScreen()
        layout.addView(titleText("Choose your character"))
        layout.addView(bodyText("Girls wear pink and glasses. Everyone has brown hair."))

        val grid = GridLayout(this).apply {
            columnCount = 4
            setPadding(12, 12, 12, 12)
        }
        Characters.all.forEach { character ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(12, 12, 12, 12)
                setBackgroundColor(if (character.id == progress.selectedCharacter) 0xFF2E7D32.toInt() else 0xFF1E3A5F.toInt())
                val preview = CharacterPreviewView(this@MainActivity).apply {
                    this.character = character
                    layoutParams = LinearLayout.LayoutParams(160, 160)
                }
                addView(preview)
                addView(bodyText(character.displayName).apply { gravity = Gravity.CENTER })
                setOnClickListener {
                    persist(progress.withCharacter(character.id))
                    showHub()
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(8, 8, 8, 8)
            }
            grid.addView(card, params)
        }
        layout.addView(grid)
        layout.addView(secondaryButton("Back") { showTitle() })
        setScreen(wrapScroll(layout))
    }

    private fun showHub() {
        val character = Characters.byId(progress.selectedCharacter)
        val layout = verticalScreen()
        layout.addView(titleText("The Impossible"))
        layout.addView(
            CharacterPreviewView(this).apply {
                this.character = character
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    180,
                )
            },
        )
        layout.addView(bodyText("Playing as ${character.displayName}"))
        layout.addView(bodyText("Banked money: ${Levels.formatAmount(progress.bankedMoney)}"))
        layout.addView(bodyText(ProgressRules.nextGoalLabel(progress)))

        Difficulty.entries.forEach { difficulty ->
            val unlocked = progress.isUnlocked(difficulty)
            val label = buildString {
                append(difficulty.displayName)
                append("  money ")
                append(Levels.formatAmount(difficulty.moneyGoal))
                append("  speed ")
                append(Levels.formatAmount(difficulty.speedGoal))
                if (progress.isLevelComplete(difficulty)) append("  done")
                else if (!unlocked) append("  locked")
            }
            layout.addView(
                primaryButton(label) {
                    if (!unlocked) {
                        toast("Finish the previous level first.")
                    } else {
                        showLevelMenu(difficulty, freePlay = false)
                    }
                }.apply { isEnabled = unlocked || progress.isLevelComplete(difficulty) },
            )
        }

        if (progress.freePlayUnlocked) {
            layout.addView(primaryButton("Free Play: games and obbies") { showFreePlay() })
        } else {
            layout.addView(bodyText("Finish Impossible to unlock free play."))
        }
        layout.addView(secondaryButton("Change character") { showCharacters() })
        setScreen(wrapScroll(layout))
    }

    private fun showLevelMenu(difficulty: Difficulty, freePlay: Boolean) {
        val layout = verticalScreen()
        layout.addView(titleText(if (freePlay) "${difficulty.displayName} free play" else difficulty.displayName))
        layout.addView(bodyText("Collect ${Levels.formatAmount(difficulty.moneyGoal)}, then touch the check mark."))
        layout.addView(bodyText("On the running machine, run until ${Levels.formatAmount(difficulty.speedGoal)} speed."))
        layout.addView(
            primaryButton(if (difficulty in progress.completedObbies && !freePlay) "Replay obby" else "Play obby") {
                if (ProgressRules.canEnterObby(progress, difficulty, freePlay)) {
                    showObby(difficulty, freePlay)
                }
            },
        )
        layout.addView(
            primaryButton(if (difficulty in progress.completedTreadmills && !freePlay) "Replay treadmill" else "Running machine") {
                if (ProgressRules.canEnterTreadmill(progress, difficulty, freePlay)) {
                    showTreadmill(difficulty, freePlay)
                }
            },
        )
        layout.addView(secondaryButton("Back") { if (freePlay) showFreePlay() else showHub() })
        setScreen(layout)
    }

    private fun showFreePlay() {
        val layout = verticalScreen()
        layout.addView(titleText("Free Play"))
        layout.addView(bodyText("Keep playing the games and the obbies."))
        Difficulty.entries.forEach { difficulty ->
            layout.addView(primaryButton("${difficulty.displayName} obby and treadmill") {
                showLevelMenu(difficulty, freePlay = true)
            })
        }
        layout.addView(primaryButton("Coin Catch game") { showCoinCatch() })
        layout.addView(secondaryButton("Back") { showHub() })
        setScreen(layout)
    }

    private fun showObby(difficulty: Difficulty, freePlay: Boolean) {
        val character = Characters.byId(progress.selectedCharacter)
        val hud = hudBar()
        val obby = ObbyView(
            context = this,
            character = character,
            blueprint = Levels.blueprint(difficulty),
            onHud = { hud.text = it },
            onFinished = { collected ->
                runOnUiThread {
                    if (!freePlay) persist(progress.completeObby(difficulty, collected))
                    toast("Check mark reached. You collected ${Levels.formatAmount(collected)}.")
                    if (!freePlay && difficulty !in progress.completedTreadmills) {
                        showTreadmill(difficulty, freePlay = false)
                    } else if (freePlay) {
                        showLevelMenu(difficulty, freePlay = true)
                    } else {
                        showHub()
                    }
                }
            },
            onNeedMoney = {
                runOnUiThread { toast("Collect all the money before the check mark.") }
            },
        )
        val screen = FrameLayout(this)
        screen.addView(obby, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        screen.addView(hud)
        screen.addView(controlPad(obby))
        screen.addView(
            secondaryButton("Hub") { if (freePlay) showFreePlay() else showHub() }.apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { setMargins(16, 16, 16, 16) }
            },
        )
        setScreen(screen) { obby.stop() }
        obby.start()
    }

    private fun showTreadmill(difficulty: Difficulty, freePlay: Boolean) {
        val character = Characters.byId(progress.selectedCharacter)
        val hud = hudBar()
        lateinit var treadmill: TreadmillView
        treadmill = TreadmillView(
            context = this,
            character = character,
            difficulty = difficulty,
            onHud = { hud.text = it },
            onFinished = {
                runOnUiThread {
                    if (!freePlay) persist(progress.completeTreadmill(difficulty))
                    toast("You reached ${Levels.formatAmount(difficulty.speedGoal)} speed.")
                    if (freePlay) showLevelMenu(difficulty, true) else showHub()
                }
            },
        )
        val runButton = primaryButton("HOLD TO RUN") {}.apply {
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> treadmill.holding = true
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> treadmill.holding = false
                }
                true
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply { setMargins(48, 24, 48, 36) }
        }
        val screen = FrameLayout(this)
        screen.addView(treadmill, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        screen.addView(hud)
        screen.addView(runButton)
        screen.addView(
            secondaryButton("Hub") { if (freePlay) showFreePlay() else showHub() }.apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { setMargins(16, 16, 16, 16) }
            },
        )
        setScreen(screen) { treadmill.stop() }
        treadmill.start()
    }

    private fun showCoinCatch() {
        val hud = hudBar()
        val game = CoinCatchView(this, Characters.byId(progress.selectedCharacter)) { hud.text = it }
        val screen = FrameLayout(this)
        screen.addView(game, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        screen.addView(hud)
        screen.addView(
            secondaryButton("Free Play") { showFreePlay() }.apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END,
                ).apply { setMargins(16, 16, 16, 16) }
            },
        )
        setScreen(screen) { game.stop() }
        game.start()
    }

    private fun controlPad(obby: ObbyView): View {
        val pad = FrameLayout(this)
        fun holdButton(label: String, gravity: Int, onHold: (Boolean) -> Unit): Button {
            return Button(this).apply {
                text = label
                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> onHold(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onHold(false)
                    }
                    true
                }
                layoutParams = FrameLayout.LayoutParams(180, 140, gravity).apply {
                    setMargins(24, 24, 24, 36)
                }
            }
        }
        pad.addView(holdButton("LEFT", Gravity.BOTTOM or Gravity.START) { obby.moveLeft = it })
        pad.addView(
            holdButton("RIGHT", Gravity.BOTTOM or Gravity.START) { obby.moveRight = it }.apply {
                (layoutParams as FrameLayout.LayoutParams).leftMargin = 220
            },
        )
        pad.addView(
            Button(this).apply {
                text = "JUMP"
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_DOWN) obby.jumpQueued = true
                    true
                }
                layoutParams = FrameLayout.LayoutParams(200, 140, Gravity.BOTTOM or Gravity.END).apply {
                    setMargins(24, 24, 24, 36)
                }
            },
        )
        return pad
    }

    private fun hudBar(): TextView = TextView(this).apply {
        setTextColor(0xFFFFFFFF.toInt())
        textSize = 18f
        setPadding(24, 20, 24, 20)
        setBackgroundColor(0x66000000)
        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
        )
    }

    private fun verticalScreen(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(36, 36, 36, 36)
        setBackgroundColor(0xFF102033.toInt())
    }

    private fun wrapScroll(content: View): ScrollView = ScrollView(this).apply {
        setBackgroundColor(0xFF102033.toInt())
        addView(content)
    }

    private fun titleText(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(0xFFFFFFFF.toInt())
        textSize = 32f
        gravity = Gravity.CENTER
        setPadding(0, 8, 0, 16)
    }

    private fun bodyText(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(0xFFE3F2FD.toInt())
        textSize = 16f
        setPadding(0, 6, 0, 6)
    }

    private fun primaryButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = 12 }
    }

    private fun secondaryButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = 12 }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
