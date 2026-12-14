package com.ajami.pes2015

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class FootballPitchView(context: Context) : GLSurfaceView(context) {
    private val pitchRenderer = PitchRenderer()
    var onGoalScored: ((Boolean) -> Unit)? = null
    var onOffsideDetected: (() -> Unit)? = null
    var onFoulDetected: ((Boolean) -> Unit)? = null
    var onCardIssued: ((Boolean) -> Unit)? = null
    var onPlayByPlay: ((String) -> Unit)? = null

    init {
        setEGLContextClientVersion(2)
        setRenderer(pitchRenderer)
        pitchRenderer.goalListener = { playerScored -> post { onGoalScored?.invoke(playerScored) } }
        pitchRenderer.offsideListener = { post { onOffsideDetected?.invoke() } }
        pitchRenderer.foulListener = { penalty -> post { onFoulDetected?.invoke(penalty) } }
        pitchRenderer.cardListener = { red -> post { onCardIssued?.invoke(red) } }
        pitchRenderer.playByPlayListener = { line -> post { onPlayByPlay?.invoke(line) } }
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
    }

    fun setControlInput(x: Float, y: Float) = pitchRenderer.setInput(x, y)
    fun shoot() = pitchRenderer.shoot()
    fun pass() = pitchRenderer.pass()
    fun resetMatch() = pitchRenderer.resetMatch()
    fun switchPlayer() = pitchRenderer.switchPlayer()
    fun cycleTactics() = pitchRenderer.cycleTactics()
    fun applyGamePlan(settings: GamePlanSettings) = pitchRenderer.applyGamePlan(settings)
    fun showChampionshipCelebration() = pitchRenderer.showChampionshipCelebration()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val widthSafe = width.coerceAtLeast(1).toFloat()
        val heightSafe = height.coerceAtLeast(1).toFloat()
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val dx = ((event.x / widthSafe) * 2f - 1f).coerceIn(-1f, 1f)
                val dy = (1f - (event.y / heightSafe) * 2f).coerceIn(-1f, 1f)
                pitchRenderer.setInput(dx, dy)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pitchRenderer.setInput(0f, 0f)
                return true
            }
        }
        return true
    }
}

private class PitchRenderer : GLSurfaceView.Renderer {
    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    @Volatile private var inputX = 0f
    @Volatile private var inputY = 0f
    private var playerX = -0.12f
    private var playerY = 0f
    private var frame = 0f
    private var leftKeeperY = 0f
    private var rightKeeperY = 0f
    private val defenderXs = FloatArray(5) { 0.40f }
    private val defenderYs = FloatArray(5) { -0.62f + it * 0.31f }
    private val defenderFouls = IntArray(5)
    private val defenderSentOff = BooleanArray(5)
    private var ballX = -0.015f
    private var ballY = 0f
    private var ballVx = 0f
    private var ballVy = 0f
    // -1: user-controlled player, 0..3: teammate, -2: loose ball.
    private var ballOwner = -1
    // Stable index of the defender carrying the ball; -1 when none.
    private var opponentOwner = -1
    private var passTarget = -1
    private var foulCooldownFrames = 0
    // 0: open play, 1: free kick, 2: penalty.
    private var setPieceType = 0
    // Tracks which team last touched the ball for corner/goal-kick decisions.
    private var lastTouchByPlayer = true
    private val teammateXs = floatArrayOf(-0.48f, -0.48f, -0.05f, -0.05f)
    private val teammateYs = floatArrayOf(-0.55f, 0.55f, -0.55f, 0.55f)
    @Volatile private var shootRequested = false
    @Volatile private var passRequested = false
    @Volatile private var resetRequested = false
    @Volatile private var switchRequested = false
    @Volatile private var tacticMode = 0
    @Volatile private var pendingGamePlan: GamePlanSettings? = null
    private var activeGamePlan = GamePlanSettings()
    @Volatile private var celebrationRequested = false
    private var celebrationFrames = 0
    @Volatile var goalListener: ((Boolean) -> Unit)? = null
    @Volatile var offsideListener: (() -> Unit)? = null
    @Volatile var foulListener: ((Boolean) -> Unit)? = null
    @Volatile var cardListener: ((Boolean) -> Unit)? = null
    @Volatile var playByPlayListener: ((String) -> Unit)? = null
    private var commentaryFrameCounter = 0
    private var lastCommentaryOwner = Int.MIN_VALUE
    private var lastCoachCommentaryPhase = -1

    fun showChampionshipCelebration() { celebrationRequested = true }
    fun shoot() { shootRequested = true }
    fun pass() { passRequested = true }
    fun resetMatch() { resetRequested = true }
    fun switchPlayer() { switchRequested = true }
    fun cycleTactics(): Int {
        tacticMode = (tacticMode + 1) % 3
        return tacticMode
    }
    fun applyGamePlan(settings: GamePlanSettings) { pendingGamePlan = settings }

    fun setInput(x: Float, y: Float) {
        inputX = x
        inputY = y
    }

    private fun resetPositions(clearDiscipline: Boolean = false) {
        playerX = -0.12f
        playerY = 0f
        for (i in 0 until 5) {
            if (clearDiscipline) {
                defenderFouls[i] = 0
                defenderSentOff[i] = false
            }
            defenderXs[i] = 0.40f + 0.08f * sin(frame + i)
            defenderYs[i] = -0.62f + i * 0.31f
        }
        ballX = playerX + 0.105f
        ballY = playerY
        ballVx = 0f
        ballVy = 0f
        leftKeeperY = 0f
        rightKeeperY = 0f
        ballOwner = -1
        opponentOwner = -1
        passTarget = -1
        foulCooldownFrames = 0
        setPieceType = 0
        lastTouchByPlayer = true
        teammateXs[0] = -0.48f; teammateYs[0] = -0.55f
        teammateXs[1] = -0.48f; teammateYs[1] = 0.55f
        teammateXs[2] = -0.05f; teammateYs[2] = -0.55f
        teammateXs[3] = -0.05f; teammateYs[3] = 0.55f
        inputX = 0f
        inputY = 0f
        shootRequested = false
        passRequested = false
        switchRequested = false
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.035f, 0.30f, 0.12f, 1f)
        val vertexShader = """
            attribute vec2 aPosition;
            void main() { gl_Position = vec4(aPosition, 0.0, 1.0); }
        """.trimIndent()
        val fragmentShader = """
            precision mediump float;
            uniform vec4 uColor;
            void main() { gl_FragColor = uColor; }
        """.trimIndent()
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, compileShader(GLES20.GL_VERTEX_SHADER, vertexShader))
            GLES20.glAttachShader(it, compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader))
            GLES20.glLinkProgram(it)
        }
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)

        if (foulCooldownFrames > 0) foulCooldownFrames -= 1
        if (celebrationRequested) {
            celebrationFrames = 900
            celebrationRequested = false
        }
        if (celebrationFrames > 0) celebrationFrames -= 1
        if (resetRequested) {
            resetPositions(clearDiscipline = true)
            resetRequested = false
        }
        val requestedPlan = pendingGamePlan
        if (requestedPlan != null) {
            activeGamePlan = requestedPlan
            val preset = GamePlanPresets.formations[
                requestedPlan.formationIndex.coerceIn(GamePlanPresets.formations.indices)
            ]
            if (requestedPlan.customPositions.size == 11) {
                // The tactical editor stores a complete XI. The current match prototype
                // simulates one controlled player plus four supporting outfield players.
                val custom = requestedPlan.customPositions
                playerX = custom[9].first
                playerY = custom[9].second
                val activeSupport = intArrayOf(5, 6, 7, 8)
                for (i in 0 until 4) {
                    teammateXs[i] = custom[activeSupport[i]].first
                    teammateYs[i] = custom[activeSupport[i]].second
                }
            } else {
                playerX = preset.controlled.first
                playerY = preset.controlled.second
                for (i in 0 until 4) {
                    teammateXs[i] = preset.teammates[i].first
                    teammateYs[i] = preset.teammates[i].second
                }
            }
            ballOwner = -1
            opponentOwner = -1
            passTarget = -1
            ballX = playerX + 0.105f
            ballY = playerY
            ballVx = 0f
            ballVy = 0f
            pendingGamePlan = null
        }
        if (switchRequested) {
            // Transfer control to the teammate nearest the ball by swapping field positions.
            var selected = -1
            var bestDistance = Float.MAX_VALUE
            for (i in 0 until 4) {
                val dx = teammateXs[i] - ballX
                val dy = teammateYs[i] - ballY
                val distance = dx * dx + dy * dy
                if (distance < bestDistance) {
                    bestDistance = distance
                    selected = i
                }
            }
            if (selected >= 0) {
                val oldX = playerX
                val oldY = playerY
                playerX = teammateXs[selected]
                playerY = teammateYs[selected]
                teammateXs[selected] = oldX
                teammateYs[selected] = oldY
                if (ballOwner == selected) ballOwner = -1
                else if (ballOwner == -1) ballOwner = selected
                if (passTarget == selected) passTarget = -1
            }
            switchRequested = false
        }

        playerX = (playerX + inputX * 0.0045f).coerceIn(-0.88f, 0.88f)
        playerY = (playerY + inputY * 0.0045f).coerceIn(-0.88f, 0.88f)
        // Teammates make small support runs toward useful passing lanes.
        for (i in 0 until 4) {
            if (ballOwner == i) {
                teammateXs[i] = (teammateXs[i] + 0.0012f).coerceAtMost(0.68f)
                teammateYs[i] += (playerY - teammateYs[i]) * 0.002f
            } else {
                val preset = GamePlanPresets.formations[
                    activeGamePlan.formationIndex.coerceIn(GamePlanPresets.formations.indices)
                ]
                val baseX = preset.teammates[i].first
                val baseY = preset.teammates[i].second
                val compactnessScale = 1.18f - activeGamePlan.compactness * 0.061f
                val laneY = baseY * compactnessScale
                val attackShift = (activeGamePlan.attackLevel - 5) * 0.035f
                val lineShift = (activeGamePlan.defensiveLine - 5) * 0.022f
                val buildUpShift = when (activeGamePlan.buildUpIndex) {
                    1 -> 0.16f // use wide channels
                    2 -> 0.25f // direct forward runs
                    else -> -0.055f // stay available for short passing
                }
                val pressShift = if (ballOwner == -3) when (activeGamePlan.pressingIndex) {
                    0 -> 0.18f
                    2 -> -0.16f
                    else -> 0.04f
                } else 0f
                val supportDistance = 0.72f + activeGamePlan.supportRange * 0.056f
                val supportX = (
                    baseX * 0.55f + ballX * 0.22f +
                        (attackShift - lineShift + buildUpShift + pressShift) * supportDistance
                    ).coerceIn(-0.82f, 0.78f)
                teammateXs[i] += (supportX - teammateXs[i]) * 0.003f
                teammateYs[i] += (laneY - teammateYs[i]) * 0.003f
            }
            teammateXs[i] = teammateXs[i].coerceIn(-0.82f, 0.78f)
            teammateYs[i] = teammateYs[i].coerceIn(-0.78f, 0.78f)
        }
        // Lightweight opponent AI: defenders shift toward the ball while preserving their lanes.
        for (i in 0 until 5) {
            if (defenderSentOff[i]) continue
            val homeY = -0.62f + i * 0.31f
            val targetX = (ballX + 0.10f).coerceIn(0.24f, 0.72f)
            val targetY = (homeY * 0.38f + ballY * 0.62f).coerceIn(-0.78f, 0.78f)
            defenderXs[i] += (targetX - defenderXs[i]) * 0.012f
            defenderYs[i] += (targetY - defenderYs[i]) * 0.018f
        }
        // Defenders can tackle a player or teammate who is holding the ball.
        if (ballOwner == -1 || ballOwner >= 0) {
            val ownerX = if (ballOwner == -1) playerX else teammateXs[ballOwner]
            val ownerY = if (ballOwner == -1) playerY else teammateYs[ballOwner]
            var pressingDefender = -1
            var closestPressure = 0.0064f
            for (i in 0 until 5) {
                if (defenderSentOff[i]) continue
                val dx = defenderXs[i] - ownerX
                val dy = defenderYs[i] - ownerY
                val distance = dx * dx + dy * dy
                if (distance < closestPressure) {
                    closestPressure = distance
                    pressingDefender = i
                }
            }
            if (pressingDefender >= 0) {
                val pressureDx = defenderXs[pressingDefender] - ownerX
                val pressureDy = defenderYs[pressingDefender] - ownerY
                val contactDistance = pressureDx * pressureDx + pressureDy * pressureDy
                val movingIntoContact = inputX * inputX + inputY * inputY > 0.20f
                if (contactDistance < 0.0018f && movingIntoContact && foulCooldownFrames == 0) {
                    // A close, high-speed challenge can be called as a foul.
                    val penalty = ownerX >= 0.68f && kotlin.math.abs(ownerY) <= 0.43f
                    setPieceType = if (penalty) 2 else 1
                    if (penalty) {
                        playerX = 0.66f
                        playerY = 0f
                        ballX = 0.79f
                        ballY = 0f
                    } else {
                        playerX = ownerX.coerceIn(-0.72f, 0.72f)
                        playerY = ownerY.coerceIn(-0.78f, 0.78f)
                        ballX = (playerX + 0.105f).coerceIn(-0.91f, 0.91f)
                        ballY = playerY
                    }
                    ballOwner = -1
                    opponentOwner = -1
                    passTarget = -1
                    ballVx = 0f
                    ballVy = 0f
                    lastTouchByPlayer = true
                    foulCooldownFrames = 180
                    defenderFouls[pressingDefender] += 1
                    val redCard = defenderFouls[pressingDefender] >= 2
                    if (redCard) defenderSentOff[pressingDefender] = true
                    cardListener?.invoke(redCard)
                    foulListener?.invoke(penalty)
                } else {
                    ballOwner = -3
                    lastTouchByPlayer = false
                    opponentOwner = pressingDefender
                    passTarget = -1
                }
            }
        }
        commentaryFrameCounter += 1
        if (commentaryFrameCounter >= 240) {
            commentaryFrameCounter = 0
            val owner = ballOwner
            if (owner != lastCommentaryOwner) {
                val line = when {
                    owner == -1 -> "بازیکن تحت کنترل دوباره صاحب توپ شده و بازی‌سازی را آغاز می‌کند."
                    owner >= 0 -> "هم‌تیمی صاحب توپ است؛ بازیکنان در حال باز شدن برای دریافت پاس هستند."
                    owner == -3 -> "حریف توپ را در اختیار گرفته؛ بازیکنان میزبان باید پرس را آغاز کنند."
                    else -> when {
                        kotlin.math.abs(ballVx) + kotlin.math.abs(ballVy) > 0.018f -> "توپ با سرعت در حال حرکت است؛ مسیر آن به سمت ${if (ballVx >= 0f) "دروازه حریف" else "دروازه میزبان"} است."
                        else -> "توپ در میانه جریان بازی جابه‌جا می‌شود."
                    }
                }
                playByPlayListener?.invoke(line)
                lastCommentaryOwner = owner
            } else if (kotlin.math.abs(inputX) + kotlin.math.abs(inputY) > 0.35f) {
                val movement = when {
                    kotlin.math.abs(inputX) > kotlin.math.abs(inputY) && inputX > 0f -> "بازیکن صاحب توپ به سمت راست زمین حرکت می‌کند."
                    kotlin.math.abs(inputX) > kotlin.math.abs(inputY) -> "بازیکن صاحب توپ به سمت چپ زمین تغییر مسیر می‌دهد."
                    inputY > 0f -> "بازیکن با حرکت رو به جلو از فضای خالی استفاده می‌کند."
                    else -> "بازیکن برای حفظ توپ به عقب و فضای امن برمی‌گردد."
                }
                playByPlayListener?.invoke(movement)
            } else if (kotlin.math.abs(ballVx) + kotlin.math.abs(ballVy) > 0.025f) {
                playByPlayListener?.invoke("توپ در حال حرکت است؛ بازیکنان برای رسیدن به توپ و پوشش فضا جابه‌جا می‌شوند.")
            } else {
                val coachPhase = (frame.toInt() / 180) % 3
                if (coachPhase != lastCoachCommentaryPhase) {
                    val coachLine = when (coachPhase) {
                        0 -> "سرمربی کنار خط با دست به بازیکنان دستور می‌دهد عرض زمین را حفظ کنند."
                        1 -> "مربی با تشویق و کف زدن بازیکنان را به ادامه حمله ترغیب می‌کند."
                        else -> "مربی با اشاره به زمین، از بازیکنان می‌خواهد در دفاع منظم بمانند."
                    }
                    playByPlayListener?.invoke(coachLine)
                    lastCoachCommentaryPhase = coachPhase
                } else {
                    playByPlayListener?.invoke("بازیکنان بدون توپ در حال تغییر جایگاه و ایجاد مسیر پاس هستند.")
                }
            }
        }

        val aimLength = sqrt(inputX * inputX + inputY * inputY)
        val aimX = if (aimLength > 0.12f) inputX / aimLength else 1f
        val aimY = if (aimLength > 0.12f) inputY / aimLength else 0f
        if (shootRequested && ballOwner == -1) {
            playByPlayListener?.invoke("بازیکن تحت کنترل شوت می‌زند؛ توپ به سمت دروازه حرکت می‌کند.")
            lastTouchByPlayer = true
            ballVx = aimX * 0.045f
            ballVy = aimY * 0.045f
            ballOwner = -2
            opponentOwner = -1
            passTarget = -1
            shootRequested = false
            passRequested = false
            setPieceType = 0
        } else if (shootRequested) {
            // Do not let a button press kick the ball when a teammate or opponent owns it.
            shootRequested = false
        }
        if (passRequested && ballOwner == -1) {
            playByPlayListener?.invoke("بازیکن صاحب توپ پاس می‌دهد؛ هم‌تیمی نزدیک برای دریافت حرکت می‌کند.")
            lastTouchByPlayer = true
            // Pick the closest teammate as the intended receiver.
            var bestDistance = Float.MAX_VALUE
            passTarget = 0
            for (i in 0 until 4) {
                val dx = teammateXs[i] - playerX
                val dy = teammateYs[i] - playerY
                val distance = dx * dx + dy * dy
                if (distance < bestDistance) {
                    bestDistance = distance
                    passTarget = i
                }
            }
            // Simplified offside check at the exact moment of the pass (team attacks right).
            var defensiveLine = -1f
            for (i in 0 until 5) defensiveLine = maxOf(defensiveLine, defenderXs[i])
            val receiverOffside = teammateXs[passTarget] > defensiveLine && teammateXs[passTarget] > ballX
            if (receiverOffside) {
                ballOwner = -1
                opponentOwner = -1
                passTarget = -1
                ballVx = 0f
                ballVy = 0f
                offsideListener?.invoke()
                passRequested = false
            } else {
            val passDx = teammateXs[passTarget] - ballX
            val passDy = teammateYs[passTarget] - ballY
            val passLength = sqrt(passDx * passDx + passDy * passDy).coerceAtLeast(0.001f)
            ballVx = (passDx / passLength) * 0.034f
            ballVy = (passDy / passLength) * 0.034f
            ballOwner = -2
            opponentOwner = -1
            setPieceType = 0
            passRequested = false
            }
        } else {
            passRequested = false
        }
        if (ballOwner == -1) {
            ballX = (playerX + 0.105f).coerceIn(-0.91f, 0.91f)
            ballY = playerY
            ballVx = 0f
            ballVy = 0f
        } else if (ballOwner >= 0) {
            ballX = (teammateXs[ballOwner] + 0.075f).coerceIn(-0.91f, 0.91f)
            ballY = teammateYs[ballOwner]
            ballVx = 0f
            ballVy = 0f
        } else if (ballOwner == -3) {
            // Keep the same defender as carrier instead of recalculating it every frame.
            val carrier = opponentOwner.coerceIn(0, 4)
            defenderXs[carrier] = (defenderXs[carrier] - 0.0015f).coerceAtLeast(-0.72f)
            defenderYs[carrier] += (0f - defenderYs[carrier]) * 0.0015f
            ballX = defenderXs[carrier] - 0.075f
            ballY = defenderYs[carrier]
            ballVx = 0f
            ballVy = 0f
            // The opponent takes a shot when approaching the user's penalty area.
            if (defenderXs[carrier] <= -0.66f) {
                ballOwner = -2
                opponentOwner = -1
                passTarget = -1
                ballVx = -0.041f
                ballVy = -ballY * 0.018f
            }
            val tackleDx = playerX - defenderXs[carrier]
            val tackleDy = playerY - defenderYs[carrier]
            if (tackleDx * tackleDx + tackleDy * tackleDy < 0.012f) {
                ballOwner = -1
                opponentOwner = -1
                passTarget = -1
                ballX = playerX + 0.105f
                ballY = playerY
            }
        } else {
            // Opponents can block a moving ball and deflect it back into play.
            for (i in 0 until 5) {
                if (defenderSentOff[i]) continue
                val defenderX = defenderXs[i]
                val defenderY = defenderYs[i]
                val dx = ballX - defenderX
                val dy = ballY - defenderY
                if (dx * dx + dy * dy < 0.0065f) {
                    ballVx = -ballVx * 0.72f
                    ballVy = if (kotlin.math.abs(ballVy) < 0.008f) {
                        if (dy >= 0f) 0.012f else -0.012f
                    } else -ballVy * 0.72f
                    // A defender controls a slow intercepted ball.
                    if (kotlin.math.abs(ballVx) + kotlin.math.abs(ballVy) < 0.022f) {
                        ballOwner = -3
                        lastTouchByPlayer = false
                        opponentOwner = i
                        passTarget = -1
                        ballVx = 0f
                        ballVy = 0f
                    }
                }
            }
            // Each goalkeeper tracks the ball independently, with bounded reaction speed.
            val keeperTargetY = (ballY * 0.88f).coerceIn(-0.34f, 0.34f)
            leftKeeperY += (keeperTargetY - leftKeeperY).coerceIn(-0.012f, 0.012f)
            rightKeeperY += (keeperTargetY - rightKeeperY).coerceIn(-0.012f, 0.012f)
            // A keeper only attempts a save when the shot is travelling toward that goal.
            val nextBallX = ballX + ballVx
            val nextBallY = ballY + ballVy
            if (ballVx < 0f && nextBallX <= -0.80f) {
                val dx = nextBallX + 0.84f
                val dy = nextBallY - leftKeeperY
                if (dx * dx + dy * dy < 0.0064f) {
                    ballVx = kotlin.math.abs(ballVx) * 0.86f
                    ballVy = (ballVy * 0.62f) + if (dy >= 0f) 0.008f else -0.008f
                }
            }
            if (ballVx > 0f && nextBallX >= 0.80f) {
                val dx = nextBallX - 0.84f
                val dy = nextBallY - rightKeeperY
                if (dx * dx + dy * dy < 0.0064f) {
                    ballVx = -kotlin.math.abs(ballVx) * 0.86f
                    ballVy = (ballVy * 0.62f) + if (dy >= 0f) 0.008f else -0.008f
                }
            }
            val rawNextX = ballX + ballVx
            val rawNextY = ballY + ballVy
            ballX = rawNextX.coerceIn(-0.94f, 0.94f)
            ballY = rawNextY.coerceIn(-0.94f, 0.94f)
            val insideGoalMouth = kotlin.math.abs(ballY) <= 0.20f
            if (insideGoalMouth && (rawNextX >= 0.90f || rawNextX <= -0.90f)) {
                val playerScored = rawNextX >= 0.90f
                resetPositions()
                goalListener?.invoke(playerScored)
            } else {
                var restartedAtBoundary = false
                // Touchline restart: move the controlled player beside the ball and award possession.
                if (kotlin.math.abs(rawNextY) >= 0.93f) {
                    playerX = (rawNextX - 0.10f).coerceIn(-0.82f, 0.82f)
                    playerY = if (rawNextY > 0f) 0.86f else -0.86f
                    ballOwner = -1
                    opponentOwner = -1
                    passTarget = -1
                    ballX = playerX + 0.105f
                    ballY = playerY
                    ballVx = 0f
                    ballVy = 0f
                    restartedAtBoundary = true
                } else if (kotlin.math.abs(rawNextX) >= 0.94f) {
                    val cornerY = if (rawNextY >= 0f) 0.84f else -0.84f
                    val isRightEnd = rawNextX > 0f
                    // If the defending side touched it last, award a corner; otherwise a goal kick.
                    val awardPlayerCorner = isRightEnd && !lastTouchByPlayer
                    val awardOpponentCorner = !isRightEnd && lastTouchByPlayer
                    if (awardPlayerCorner) {
                        playerX = 0.72f
                        playerY = cornerY
                        ballOwner = -1
                        opponentOwner = -1
                        ballX = playerX + 0.105f
                        ballY = playerY
                    } else if (awardOpponentCorner) {
                        val cornerDefender = if (cornerY > 0f) 4 else 0
                        defenderXs[cornerDefender] = -0.82f
                        defenderYs[cornerDefender] = cornerY
                        ballOwner = -3
                        lastTouchByPlayer = false
                        opponentOwner = cornerDefender
                        ballX = defenderXs[cornerDefender] - 0.075f
                        ballY = defenderYs[cornerDefender]
                    } else if (isRightEnd) {
                        var nearest = 0
                        var nearestDistance = Float.MAX_VALUE
                        for (i in 0 until 5) {
                            val dx = defenderXs[i] - 0.72f
                            val dy = defenderYs[i] - rawNextY.coerceIn(-0.70f, 0.70f)
                            val distance = dx * dx + dy * dy
                            if (distance < nearestDistance) {
                                nearestDistance = distance
                                nearest = i
                            }
                        }
                        defenderXs[nearest] = 0.72f
                        defenderYs[nearest] = rawNextY.coerceIn(-0.70f, 0.70f)
                        ballOwner = -3
                        lastTouchByPlayer = false
                        opponentOwner = nearest
                        ballX = defenderXs[nearest] - 0.075f
                        ballY = defenderYs[nearest]
                    } else {
                        playerX = -0.72f
                        playerY = rawNextY.coerceIn(-0.70f, 0.70f)
                        ballOwner = -1
                        opponentOwner = -1
                        ballX = playerX + 0.105f
                        ballY = playerY
                    }
                    passTarget = -1
                    ballVx = 0f
                    ballVy = 0f
                    restartedAtBoundary = true
                }
                if (!restartedAtBoundary) {
                // A pass becomes controlled possession when it reaches its intended receiver.
                if (passTarget >= 0) {
                    val dx = ballX - teammateXs[passTarget]
                    val dy = ballY - teammateYs[passTarget]
                    if (dx * dx + dy * dy < 0.012f) {
                        ballOwner = passTarget
                        opponentOwner = -1
                        passTarget = -1
                        ballVx = 0f
                        ballVy = 0f
                    }
                }
                // The user can recover a loose ball by moving close to it.
                if (ballOwner == -2) {
                    val playerDx = ballX - playerX
                    val playerDy = ballY - playerY
                    if (playerDx * playerDx + playerDy * playerDy < 0.010f) {
                        ballOwner = -1
                        opponentOwner = -1
                        passTarget = -1
                        ballVx = 0f
                        ballVy = 0f
                    }
                }
                // Keep the ball inside the touchlines when it reaches the boundary.
                ballVx *= 0.985f
                ballVy *= 0.985f
                }
            }
        }
        frame += 0.035f

        rect(-1f, -1f, 1f, 1f, 0.035f, 0.34f, 0.13f)
        for (i in 0 until 8) {
            val x0 = -1f + i * 0.25f
            rect(x0, -1f, x0 + 0.125f, 1f, 0.04f, 0.38f, 0.15f)
        }

        line(-0.91f, -0.91f, 0.91f, -0.91f, 0.91f, 0.91f, -0.91f, 0.91f, -0.91f, -0.91f)
        line(0f, -0.91f, 0f, 0.91f)
        circle(0f, 0f, 0.19f, 0.9f, 0.95f, 0.9f, false)
        rectOutline(-0.91f, -0.43f, -0.68f, 0.43f)
        rectOutline(0.68f, -0.43f, 0.91f, 0.43f)
        rectOutline(-0.91f, -0.22f, -0.82f, 0.22f)
        rectOutline(0.82f, -0.22f, 0.91f, 0.22f)

        // Technical areas, benches and coaching staff on both touchlines.
        rect(-0.84f, -0.985f, -0.42f, -0.965f, 0.10f, 0.11f, 0.12f)
        rect(0.42f, -0.985f, 0.84f, -0.965f, 0.10f, 0.11f, 0.12f)
        line(-0.84f, -0.91f, -0.84f, -0.99f, -0.42f, -0.99f, -0.42f, -0.91f)
        line(0.42f, -0.91f, 0.42f, -0.99f, 0.84f, -0.99f, 0.84f, -0.91f)
        drawCoach(-0.66f, -0.955f, true, frame)
        drawCoach(0.66f, -0.955f, false, frame)
        drawAssistant(-0.79f, -0.955f, true, frame + 1.7f)
        drawAssistant(0.79f, -0.955f, false, frame + 1.7f)

        for (i in 0 until 5) {
            if (defenderSentOff[i]) continue
            circle(defenderXs[i], defenderYs[i], 0.047f, 0.92f, 0.16f, 0.12f, true)
            if (ballOwner == -3 && kotlin.math.abs(ballX - (defenderXs[i] - 0.075f)) < 0.04f) {
                circle(defenderXs[i], defenderYs[i], 0.064f, 1f, 0.82f, 0.12f, false)
            }
        }
        circle(0.84f, rightKeeperY, 0.052f, 0.98f, 0.85f, 0.12f, true)
        circle(-0.84f, leftKeeperY, 0.052f, 0.98f, 0.85f, 0.12f, true)

        for (i in 0 until 4) {
            circle(teammateXs[i], teammateYs[i], 0.045f, 0.12f, 0.42f, 1f, true)
            if (ballOwner == i) {
                circle(teammateXs[i], teammateYs[i], 0.062f, 1f, 0.92f, 0.18f, false)
            }
        }

        circle(playerX, playerY, 0.061f, 0.08f, 0.48f, 1f, true)
        circle(playerX, playerY, 0.074f, 1f, 1f, 1f, false)
        if (setPieceType != 0) {
            // Highlight the restart spot and give the player a clear visual cue.
            circle(ballX, ballY, if (setPieceType == 2) 0.070f else 0.055f, 1f, 0.86f, 0.16f, false)
            if (setPieceType == 2) {
                circle(0.79f, 0f, 0.11f, 1f, 0.86f, 0.16f, false)
            }
        }
        circle(ballX, ballY, 0.025f, 1f, 1f, 1f, true)

        // Championship scene: captain raises a cup overhead, teammates celebrate,
        // and lightweight confetti falls for a short offline animation.
        if (celebrationFrames > 0) {
            val pulse = sin(frame * 5f) * 0.018f
            val captainX = 0f
            val captainY = -0.10f + pulse
            circle(captainX, captainY, 0.078f, 0.08f, 0.42f, 1f, true)
            circle(captainX, captainY + 0.105f, 0.045f, 0.92f, 0.70f, 0.52f, true)
            // Raised arms form a clear V shape.
            line(-0.025f, captainY + 0.035f, -0.105f, captainY + 0.22f, -0.15f, captainY + 0.31f)
            line(0.025f, captainY + 0.035f, 0.105f, captainY + 0.22f, 0.15f, captainY + 0.31f)
            // Trophy cup, handles, stem and base, held high above the captain.
            val cupY = captainY + 0.39f
            rect(-0.075f, cupY, 0.075f, cupY + 0.105f, 1f, 0.78f, 0.12f)
            line(-0.075f, cupY + 0.085f, -0.13f, cupY + 0.085f, -0.13f, cupY + 0.025f, -0.075f, cupY + 0.025f)
            line(0.075f, cupY + 0.085f, 0.13f, cupY + 0.085f, 0.13f, cupY + 0.025f, 0.075f, cupY + 0.025f)
            rect(-0.018f, cupY - 0.035f, 0.018f, cupY, 1f, 0.78f, 0.12f)
            rect(-0.055f, cupY - 0.055f, 0.055f, cupY - 0.035f, 1f, 0.78f, 0.12f)
            // Teammates gather around the captain with raised arms.
            for (i in 0 until 4) {
                val side = if (i % 2 == 0) -1f else 1f
                val row = if (i < 2) 0f else 1f
                val tx = side * (0.22f + row * 0.10f)
                val ty = -0.18f + row * 0.22f + sin(frame * 4f + i) * 0.025f
                circle(tx, ty, 0.052f, 0.10f, 0.48f, 1f, true)
                circle(tx, ty + 0.075f, 0.032f, 0.92f, 0.70f, 0.52f, true)
                line(tx - 0.02f, ty + 0.02f, tx - 0.075f, ty + 0.15f)
                line(tx + 0.02f, ty + 0.02f, tx + 0.075f, ty + 0.15f)
            }
            for (i in 0 until 18) {
                val x = (((i * 37) % 100) / 50f - 1f)
                val fall = ((frame * (0.012f + (i % 4) * 0.002f) + i * 0.17f) % 1.65f)
                val y = 0.95f - fall
                val size = 0.012f + (i % 3) * 0.004f
                val red = if (i % 3 == 0) 1f else 0.20f
                val green = if (i % 3 == 1) 0.92f else 0.72f
                val blue = if (i % 3 == 2) 1f else 0.18f
                rect(x, y, x + size, y + size * 1.8f, red, green, blue)
            }
        }
    }


    private fun drawAssistant(x: Float, y: Float, home: Boolean, time: Float) {
        val r = if (home) 0.12f else 0.78f
        val g = if (home) 0.40f else 0.16f
        val b = if (home) 0.82f else 0.12f
        val gesture = sin(time * 2.8f) * 0.018f
        rect(x - 0.020f, y - 0.078f, x - 0.003f, y - 0.025f, 0.12f, 0.13f, 0.15f)
        rect(x + 0.003f, y - 0.078f, x + 0.020f, y - 0.025f, 0.12f, 0.13f, 0.15f)
        rect(x - 0.036f, y - 0.025f, x + 0.036f, y + 0.060f, r, g, b)
        circle(x, y + 0.105f, 0.030f, 0.70f, 0.46f, 0.33f, true)
        rect(x - 0.030f, y + 0.119f, x + 0.030f, y + 0.137f, 0.10f, 0.065f, 0.04f)
        // Clipboard held in one hand; the free hand signals instructions.
        rect(x + 0.045f, y + 0.005f, x + 0.082f, y + 0.055f, 0.12f, 0.14f, 0.16f)
        line(x + 0.052f, y + 0.044f, x + 0.075f, y + 0.044f)
        line(x + 0.052f, y + 0.032f, x + 0.075f, y + 0.032f)
        line(x - 0.032f, y + 0.04f, x - 0.060f, y + 0.005f, x - 0.078f, y + 0.025f + gesture)
    }

    private fun drawCoach(x: Float, y: Float, home: Boolean, time: Float) {
        val teamR = if (home) 0.08f else 0.72f
        val teamG = if (home) 0.34f else 0.12f
        val teamB = if (home) 0.88f else 0.10f
        val phase = (time * 0.55f).toInt() % 3
        val motion = sin(time * 2.2f + if (home) 0f else 1.4f) * 0.025f
        rect(x - 0.025f, y - 0.085f, x - 0.004f, y - 0.025f, 0.10f, 0.12f, 0.16f)
        rect(x + 0.004f, y - 0.085f, x + 0.025f, y - 0.025f, 0.10f, 0.12f, 0.16f)
        rect(x - 0.033f, y - 0.092f, x - 0.002f, y - 0.078f, 0.025f, 0.025f, 0.03f)
        rect(x + 0.002f, y - 0.092f, x + 0.033f, y - 0.078f, 0.025f, 0.025f, 0.03f)
        rect(x - 0.045f, y - 0.025f, x + 0.045f, y + 0.075f, teamR, teamG, teamB)
        rect(x - 0.012f, y + 0.065f, x + 0.012f, y + 0.09f, 0.72f, 0.48f, 0.34f)
        circle(x, y + 0.125f, 0.034f, 0.72f, 0.48f, 0.34f, true)
        rect(x - 0.034f, y + 0.139f, x + 0.034f, y + 0.16f, 0.12f, 0.075f, 0.045f)
        line(x - 0.018f, y + 0.065f, x, y + 0.025f, x + 0.018f, y + 0.065f)
        // Rotate between pointing, applauding and calling instructions.
        when (phase) {
            0 -> {
                line(x - 0.04f, y + 0.05f, x - 0.075f, y + 0.015f, x - 0.10f, y + 0.045f + motion)
                line(x + 0.04f, y + 0.05f, x + 0.075f, y + 0.015f, x + 0.10f, y + 0.045f - motion)
            }
            1 -> {
                line(x - 0.04f, y + 0.05f, x - 0.055f, y + 0.105f, x - 0.012f, y + 0.115f)
                line(x + 0.04f, y + 0.05f, x + 0.055f, y + 0.105f, x + 0.012f, y + 0.115f)
            }
            else -> {
                line(x - 0.04f, y + 0.05f, x - 0.075f, y + 0.12f, x - 0.085f, y + 0.18f + motion)
                line(x + 0.04f, y + 0.05f, x + 0.075f, y + 0.015f, x + 0.10f, y + 0.035f)
            }
        }
        rect(x + 0.105f, y - 0.005f, x + 0.145f, y + 0.035f, 0.08f, 0.09f, 0.11f)
        line(x + 0.11f, y + 0.028f, x + 0.14f, y + 0.028f)
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun rect(left: Float, bottom: Float, right: Float, top: Float, r: Float, g: Float, b: Float) {
        draw(floatArrayOf(left,bottom, right,bottom, right,top, left,bottom, right,top, left,top),
            GLES20.GL_TRIANGLES, r,g,b,1f)
    }

    private fun rectOutline(left: Float, bottom: Float, right: Float, top: Float) {
        line(left,bottom, right,bottom, right,top, left,top, left,bottom)
    }

    private fun line(vararg points: Float) {
        draw(points, GLES20.GL_LINE_STRIP, 0.92f,0.96f,0.90f,1f, 2.2f)
    }

    private fun circle(cx: Float, cy: Float, radius: Float, r: Float, g: Float, b: Float, filled: Boolean) {
        val points = ArrayList<Float>()
        if (filled) {
            points.add(cx); points.add(cy)
        }
        for (i in 0..32) {
            val a = (i * 2.0 * Math.PI / 32.0).toFloat()
            points.add(cx + cos(a) * radius)
            points.add(cy + sin(a) * radius)
        }
        if (filled) {
            points.add(cx + radius); points.add(cy)
        }
        draw(points.toFloatArray(), if (filled) GLES20.GL_TRIANGLE_FAN else GLES20.GL_LINE_LOOP, r,g,b,1f, 2f)
    }

    private fun draw(points: FloatArray, mode: Int, r: Float, g: Float, b: Float, a: Float, width: Float = 1f) {
        val buffer: FloatBuffer = ByteBuffer.allocateDirect(points.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().put(points)
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 2, GLES20.GL_FLOAT, false, 0, buffer)
        GLES20.glUniform4f(colorHandle, r,g,b,a)
        GLES20.glLineWidth(width)
        GLES20.glDrawArrays(mode, 0, points.size / 2)
        GLES20.glDisableVertexAttribArray(positionHandle)
    }
}
