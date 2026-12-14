package com.ajami.pes2015

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs

class MainActivity : Activity() {

    companion object {
        init {
            System.loadLibrary("pes2015_native")
        }
    }

    private lateinit var pitch: FootballPitchView
    private lateinit var scoreboard: Scoreboard2027View
    private lateinit var commentary: MatchCommentary
    private var currentGamePlan = GamePlanSettings()
    private val clockHandler = Handler(Looper.getMainLooper())
    private val varHandler = Handler(Looper.getMainLooper())
    private var varReviewRunnable: Runnable? = null
    private var matchSeconds = 0
    private var homeGoals = 0
    private var awayGoals = 0
    private var homeTeamName = "HOME"
    private var awayTeamName = "AWAY"
    private val clockTick = object : Runnable {
        override fun run() {
            matchSeconds += 1
            scoreboard.setClock(String.format("%02d:%02d", matchSeconds / 60, matchSeconds % 60))
            commentary.onMatchClock(matchSeconds, homeTeamName, awayTeamName, homeGoals, awayGoals)
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pitch = FootballPitchView(this)
        commentary = MatchCommentary(this)
        pitch.onPlayByPlay = { line -> commentary.playByPlay(line) }
        homeTeamName = intent.getStringExtra("home_team_name") ?: "HOME"
        awayTeamName = intent.getStringExtra("away_team_name") ?: "AWAY"
        scoreboard = Scoreboard2027View(this).apply {
            setTeams(
                homeTeamName,
                awayTeamName
            )
            setCompetition(
                intent.getStringExtra("competition_id") ?: "uefa_champions",
                intent.getStringExtra("competition_name")
            )
            setScore(0, 0)
            setClock("00:00")
        }
        val varStatus = TextView(this).apply {
            text = "VAR | CHECKING INCIDENT..."
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(24, 16, 24, 16)
            setBackgroundColor(0xDD172554.toInt())
            visibility = android.view.View.GONE
        }
        pitch.onOffsideDetected = {
            commentary.offside()
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = "VAR | OFFSIDE - INDIRECT FREE KICK"
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2400L)
        }
        pitch.onFoulDetected = { penalty ->
            commentary.foul(penalty)
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = if (penalty) {
                "FOUL IN THE BOX | PENALTY TO HOME"
            } else {
                "FOUL | FREE KICK TO HOME"
            }
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2600L)
        }
        pitch.onCardIssued = { redCard ->
            commentary.card(redCard)
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = if (redCard) {
                "RED CARD | AWAY PLAYER SENT OFF"
            } else {
                "YELLOW CARD | WARNING TO AWAY PLAYER"
            }
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2600L)
        }
        pitch.onGoalScored = { playerScored ->
            commentary.goal(playerScored)
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = "VAR | GOAL CHECK..."
            varStatus.visibility = android.view.View.VISIBLE
            val review = Runnable {
                if (playerScored) homeGoals += 1 else awayGoals += 1
                scoreboard.setScore(homeGoals, awayGoals)
                varStatus.text = "VAR | GOAL CONFIRMED"
                varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 1800L)
                varReviewRunnable = null
            }
            varReviewRunnable = review
            varHandler.postDelayed(review, 2200L)
        }
        val controls = TouchControlsView(
            context = this,
            onMove = { x, y -> pitch.setControlInput(x, y) },
            onKick = { pitch.shoot() },
            onPass = { pitch.pass() }
        )
        val hint = TextView(this).apply {
            text = "OFFLINE FOOTBALL | TOUCH: JOYSTICK, PASS & SHOOT\nGAMEPAD: ANALOG MOVE, A SHOOT, X PASS"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(16, 12, 16, 12)
            setBackgroundColor(0x99000000.toInt())
        }
        val languageButton = Button(this).apply {
            text = "COMMENTARY: فارسی"
            setOnClickListener {
                val next = if (commentary.currentLanguage() == MatchCommentary.Language.PERSIAN) {
                    MatchCommentary.Language.ENGLISH
                } else {
                    MatchCommentary.Language.PERSIAN
                }
                commentary.setLanguage(next)
                text = if (next == MatchCommentary.Language.PERSIAN) "COMMENTARY: فارسی" else "COMMENTARY: ENGLISH"
            }
        }
        val crowdButton = Button(this).apply {
            text = "CROWD CHANTS: ON"
            setOnClickListener {
                val enabled = !commentary.isCrowdEnabled()
                commentary.setCrowdEnabled(enabled)
                text = if (enabled) "CROWD CHANTS: ON" else "CROWD CHANTS: OFF"
                if (enabled) commentary.chant()
            }
        }

        val restart = Button(this).apply {
            text = "RESTART MATCH"
            setOnClickListener {
                homeGoals = 0
                awayGoals = 0
                scoreboard.setScore(0, 0)
                matchSeconds = 0
                scoreboard.setClock("00:00")
                varReviewRunnable?.let(varHandler::removeCallbacks)
                varReviewRunnable = null
                varStatus.visibility = android.view.View.GONE
                pitch.resetMatch()
            }
        }
        val switchPlayer = Button(this).apply {
            text = "SWITCH PLAYER"
            setOnClickListener { pitch.switchPlayer() }
        }
        val tactics = Button(this).apply {
            text = "TACTICS: BALANCED"
            setOnClickListener {
                text = when (pitch.cycleTactics()) {
                    1 -> "TACTICS: ATTACKING"
                    2 -> "TACTICS: DEFENSIVE"
                    else -> "TACTICS: BALANCED"
                }
            }
        }

        val celebration = Button(this).apply {
            text = "TROPHY CELEBRATION"
            setOnClickListener {
                pitch.showChampionshipCelebration()
                varStatus.text = "CHAMPIONS | TROPHY LIFT!"
                varStatus.visibility = android.view.View.VISIBLE
                varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 5000L)
            }
        }

        val gamePlan = Button(this).apply {
            text = "GAME PLAN"
            setOnClickListener {
                GamePlanDialog.show(this@MainActivity, currentGamePlan) { updated ->
                    currentGamePlan = updated
                    pitch.applyGamePlan(updated)
                    val formationName = GamePlanPresets.formations[updated.formationIndex].name
                    varStatus.text = "GAME PLAN APPLIED | $formationName"
                    varStatus.visibility = android.view.View.VISIBLE
                    varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2400L)
                }
            }
        }

        val root = FrameLayout(this)
        root.addView(pitch, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(controls, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(varStatus, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        root.addView(scoreboard, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            leftMargin = (12f * resources.displayMetrics.density).toInt()
            rightMargin = (12f * resources.displayMetrics.density).toInt()
            topMargin = (10f * resources.displayMetrics.density).toInt()
        })
        root.addView(languageButton, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply {
            topMargin = (76f * resources.displayMetrics.density).toInt()
            leftMargin = (8f * resources.displayMetrics.density).toInt()
        })
        root.addView(crowdButton, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = (76f * resources.displayMetrics.density).toInt()
            rightMargin = (8f * resources.displayMetrics.density).toInt()
        })
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ))
        root.addView(restart, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ))
        root.addView(switchPlayer, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END
        ))
        root.addView(tactics, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START
        ))
        root.addView(celebration, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = (48f * resources.displayMetrics.density).toInt()
        })
        root.addView(gamePlan, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = (96f * resources.displayMetrics.density).toInt()
        })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (::pitch.isInitialized) pitch.onResume()
        clockHandler.removeCallbacks(clockTick)
        clockHandler.postDelayed(clockTick, 1000L)
    }

    override fun onPause() {
        clockHandler.removeCallbacks(clockTick)
        varReviewRunnable?.let(varHandler::removeCallbacks)
        varReviewRunnable = null
        if (::pitch.isInitialized) pitch.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        if (::commentary.isInitialized) commentary.release()
        super.onDestroy()
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_MOVE &&
            event.isFromSource(InputDevice.SOURCE_JOYSTICK)
        ) {
            val x = event.getAxisValue(MotionEvent.AXIS_X)
                .takeIf { abs(it) > 0.12f } ?: 0f
            val y = event.getAxisValue(MotionEvent.AXIS_Y)
                .takeIf { abs(it) > 0.12f } ?: 0f
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            pitch.setControlInput(
                (if (abs(x) > 0f) x else hatX).coerceIn(-1f, 1f),
                (if (abs(y) > 0f) y else hatY).coerceIn(-1f, 1f)
            )
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> {
                    pitch.shoot()
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_X -> {
                    pitch.pass()
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
