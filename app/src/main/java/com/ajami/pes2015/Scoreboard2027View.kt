package com.ajami.pes2015

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Offline English broadcast scoreboard with competition-specific 2026/27 themes. */
class Scoreboard2027View(context: Context) : LinearLayout(context) {
    private val homeName = label("HOME", 12f, Color.WHITE, true)
    private val awayName = label("AWAY", 12f, Color.WHITE, true)
    private val homeScore = label("0", 25f, Color.WHITE, true)
    private val awayScore = label("0", 25f, Color.WHITE, true)
    private val clock = label("00:00", 14f, Color.WHITE, true)
    private val phase = label("1ST HALF", 10f, 0xffcbd5e1.toInt(), false)
    private val homeCards = label("Y 0   R 0", 9f, Color.WHITE, false)
    private val awayCards = label("Y 0   R 0", 9f, Color.WHITE, false)
    private val live = label("● LIVE", 9f, 0xffff5b5b.toInt(), true)
    private val competitionTitle = label("EXHIBITION MATCH 2026/27", 9f, 0xff75c7ff.toInt(), true)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(6), dp(10), dp(6))
        applyPalette(0xff1b2c49.toInt(), 0xff8abfff.toInt())

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(competitionTitle, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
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

    fun setCompetition(id: String, displayName: String? = null) {
        val style = when {
            id.startsWith("eng_") || id.contains("premier") ->
                Triple(0xff6d28d9.toInt(), 0xff22d3ee.toInt(), "PREMIER LEAGUE")
            id.startsWith("uefa_") || id.contains("champions") ->
                Triple(0xff123b85.toInt(), 0xffffd166.toInt(), "UEFA COMPETITIONS")
            id.startsWith("iran_") ->
                Triple(0xff075e3b.toInt(), 0xffa7f3d0.toInt(), "IRANIAN FOOTBALL")
            id.startsWith("afc_") || id.startsWith("asean_") ->
                Triple(0xff7f1d1d.toInt(), 0xfffca5a5.toInt(), "AFC COMPETITIONS")
            id.startsWith("fifa_") ->
                Triple(0xff164e63.toInt(), 0xff67e8f9.toInt(), "FIFA COMPETITIONS")
            id.startsWith("esp_") ->
                Triple(0xff991b1b.toInt(), 0xfffca5a5.toInt(), "SPANISH FOOTBALL")
            id.startsWith("ger_") ->
                Triple(0xff292524.toInt(), 0xfffbbf24.toInt(), "GERMAN FOOTBALL")
            id.startsWith("ita_") ->
                Triple(0xff14532d.toInt(), 0xff86efac.toInt(), "ITALIAN FOOTBALL")
            id.startsWith("fra_") ->
                Triple(0xff1e3a8a.toInt(), 0xff93c5fd.toInt(), "FRENCH FOOTBALL")
            id.startsWith("copa_") || id.startsWith("concacaf_") ->
                Triple(0xff7c2d12.toInt(), 0xfffdba74.toInt(), "CONTINENTAL CUP")
            id.startsWith("caf_") ->
                Triple(0xff713f12.toInt(), 0xfffde68a.toInt(), "CAF COMPETITIONS")
            id.startsWith("ofc_") ->
                Triple(0xff164e63.toInt(), 0xffa5f3fc.toInt(), "OFC COMPETITIONS")
            else -> Triple(0xff1b2c49.toInt(), 0xff8abfff.toInt(), "FOOTBALL 2027")
        }
        competitionTitle.text = "${displayName ?: style.third} 2026/27"
        applyPalette(style.first, style.second)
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
        homeCards.text = "Y $homeYellow   R $homeRed"
        awayCards.text = "Y $awayYellow   R $awayRed"
    }

    private fun applyPalette(primary: Int, accent: Int) {
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0xee071426.toInt(), primary, 0xee071426.toInt())
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), accent)
        }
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