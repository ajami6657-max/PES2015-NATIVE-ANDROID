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
    private lateinit var clock: TextView
    private var currentGamePlan = GamePlanSettings()
    private val clockHandler = Handler(Looper.getMainLooper())
    private val varHandler = Handler(Looper.getMainLooper())
    private var varReviewRunnable: Runnable? = null
    private var matchSeconds = 0
    private val clockTick = object : Runnable {
        override fun run() {
            matchSeconds += 1
            clock.text = String.format("%02d:%02d", matchSeconds / 60, matchSeconds % 60)
            clockHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pitch = FootballPitchView(this)
        var playerGoals = 0
        var opponentGoals = 0
        val score = TextView(this).apply {
            text = "ما 0 - 0 حریف"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(20, 10, 20, 10)
            setBackgroundColor(0x99000000.toInt())
        }
        clock = TextView(this).apply {
            text = "00:00"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(16, 10, 16, 10)
            setBackgroundColor(0x99000000.toInt())
        }
        val varStatus = TextView(this).apply {
            text = "VAR | در حال بررسی صحنه..."
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(24, 16, 24, 16)
            setBackgroundColor(0xDD172554.toInt())
            visibility = android.view.View.GONE
        }
        pitch.onOffsideDetected = {
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = "VAR | آفساید تشخیص داده شد؛ ضربه آزاد غیرمستقیم"
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2400L)
        }
        pitch.onFoulDetected = { penalty ->
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = if (penalty) {
                "خطا در محوطه جریمه | پنالتی برای ما"
            } else {
                "خطا اعلام شد | ضربه آزاد برای ما"
            }
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2600L)
        }
        pitch.onCardIssued = { redCard ->
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = if (redCard) {
                "کارت قرمز | بازیکن حریف اخراج شد"
            } else {
                "کارت زرد | اخطار به بازیکن حریف"
            }
            varStatus.visibility = android.view.View.VISIBLE
            varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 2600L)
        }
        pitch.onGoalScored = { playerScored ->
            varReviewRunnable?.let(varHandler::removeCallbacks)
            varStatus.text = "VAR | در حال بررسی گل..."
            varStatus.visibility = android.view.View.VISIBLE
            val review = Runnable {
                if (playerScored) playerGoals += 1 else opponentGoals += 1
                score.text = "ما $playerGoals - $opponentGoals حریف"
                varStatus.text = "VAR | گل تأیید شد"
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
            text = "فوتبال آفلاین | لمس: جوی‌استیک، پاس و شوت\nدسته: آنالوگ برای حرکت، A شوت، X پاس"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(16, 12, 16, 12)
            setBackgroundColor(0x99000000.toInt())
        }
        val restart = Button(this).apply {
            text = "شروع مجدد"
            setOnClickListener {
                playerGoals = 0
                opponentGoals = 0
                score.text = "ما 0 - 0 حریف"
                matchSeconds = 0
                clock.text = "00:00"
                varReviewRunnable?.let(varHandler::removeCallbacks)
                varReviewRunnable = null
                varStatus.visibility = android.view.View.GONE
                pitch.resetMatch()
            }
        }
        val switchPlayer = Button(this).apply {
            text = "تعویض بازیکن"
            setOnClickListener { pitch.switchPlayer() }
        }
        val tactics = Button(this).apply {
            text = "تاکتیک: متعادل"
            setOnClickListener {
                text = when (pitch.cycleTactics()) {
                    1 -> "تاکتیک: هجومی"
                    2 -> "تاکتیک: دفاعی"
                    else -> "تاکتیک: متعادل"
                }
            }
        }

        val celebration = Button(this).apply {
            text = "جشن قهرمانی"
            setOnClickListener {
                pitch.showChampionshipCelebration()
                varStatus.text = "قهرمان مسابقات | جام بالای سر!"
                varStatus.visibility = android.view.View.VISIBLE
                varHandler.postDelayed({ varStatus.visibility = android.view.View.GONE }, 5000L)
            }
        }

        val gamePlan = Button(this).apply {
            text = "Game Plan | برنامه بازی"
            setOnClickListener {
                GamePlanDialog.show(this@MainActivity, currentGamePlan) { updated ->
                    currentGamePlan = updated
                    pitch.applyGamePlan(updated)
                    val formationName = GamePlanPresets.formations[updated.formationIndex].name
                    varStatus.text = "برنامه بازی اعمال شد | آرایش $formationName"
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
        root.addView(score, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ))
        root.addView(clock, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ))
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
