package com.ajami.pes2015

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Offline 2027 broadcast-style football scorebug. */
class Scoreboard2027View(context: Context) : LinearLayout(context) {
    private val homeName = label("میزبان", 12f, Color.WHITE, true)
    private val awayName = label("میهمان", 12f, Color.WHITE, true)
    private val homeScore = label("0", 25f, Color.WHITE, true)
    private val awayScore = label("0", 25f, Color.WHITE, true)
    private val clock = label("00:00", 14f, Color.WHITE, true)
    private val phase = label("نیمه اول", 10f, 0xffcbd5e1.toInt(), false)
    private val homeCards = label("🟨 0   🟥 0", 9f, Color.WHITE, false)
    private val awayCards = label("🟨 0   🟥 0", 9f, Color.WHITE, false)
    private val live = label("● LIVE", 9f, 0xffff5b5b.toInt(), true)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(6), dp(10), dp(6))
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0xee071426.toInt(), 0xf51b2c49.toInt(), 0xee071426.toInt())
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), 0xff399cff.toInt())
        }

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("FOOTBALL 2027", 9f, 0xff75c7ff.toInt(), true),
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        header.addView(live)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        val home = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
        }
        home.addView(homeName)
        home.addView(homeCards)
        row.addView(home, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(homeScore, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        row.addView(label("  :  ", 19f, 0xff8abfff.toInt(), true))
        row.addView(awayScore, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        val away = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
        }
        away.addView(awayName)
        away.addView(awayCards)
        row.addView(away, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val footer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        footer.addView(phase)
        footer.addView(label("   •   ", 10f, 0xff64748b.toInt(), false))
        footer.addView(clock)
        addView(footer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun setTeams(home: String, away: String) {
        homeName.text = home
        awayName.text = away
    }

    fun setScore(home: Int, away: Int) {
        homeScore.text = home.toString()
        awayScore.text = away.toString()
    }

    fun setClock(value: String) { clock.text = value }

    fun setPhase(value: String) { phase.text = value }

    fun setCards(homeYellow: Int, homeRed: Int, awayYellow: Int, awayRed: Int) {
        homeCards.text = "🟨 $homeYellow   🟥 $homeRed"
        awayCards.text = "🟨 $awayYellow   🟥 $awayRed"
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(context).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            setPadding(dp(3), dp(1), dp(3), dp(1))
            maxLines = 1
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}