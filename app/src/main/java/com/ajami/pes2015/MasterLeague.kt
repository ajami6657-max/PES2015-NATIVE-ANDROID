package com.ajami.pes2015

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

/**
 * Offline Master League career save.
 * Results are explicitly simulated career fixtures; no unverified player identities are generated.
 */
data class MasterLeagueSave(
    val clubId: String,
    val season: Int = 2026,
    val week: Int = 1,
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val budget: Long = 25_000_000L
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}

object MasterLeagueStore {
    private const val PREFS = "master_league_offline"
    private const val KEY = "career_save"

    fun load(context: Context): MasterLeagueSave? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return null
        return runCatching {
            val j = org.json.JSONObject(raw)
            MasterLeagueSave(
                clubId = j.getString("clubId"),
                season = j.optInt("season", 2026),
                week = j.optInt("week", 1),
                played = j.optInt("played", 0),
                wins = j.optInt("wins", 0),
                draws = j.optInt("draws", 0),
                losses = j.optInt("losses", 0),
                goalsFor = j.optInt("goalsFor", 0),
                goalsAgainst = j.optInt("goalsAgainst", 0),
                points = j.optInt("points", 0),
                budget = j.optLong("budget", 25_000_000L)
            )
        }.getOrNull()
    }

    fun save(context: Context, save: MasterLeagueSave) {
        val j = org.json.JSONObject().apply {
            put("clubId", save.clubId); put("season", save.season); put("week", save.week)
            put("played", save.played); put("wins", save.wins); put("draws", save.draws)
            put("losses", save.losses); put("goalsFor", save.goalsFor)
            put("goalsAgainst", save.goalsAgainst); put("points", save.points)
            put("budget", save.budget)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, j.toString()).apply()
    }

    fun simulateFixture(save: MasterLeagueSave, home: Boolean, seed: Int = save.week): MasterLeagueSave {
        val homeGoals = (seed * 7 + 3) % 4
        val awayGoals = (seed * 5 + 1) % 3
        val scored = if (home) homeGoals else awayGoals
        val conceded = if (home) awayGoals else homeGoals
        val win = scored > conceded
        val draw = scored == conceded
        val completed = save.copy(
            week = save.week + 1,
            played = save.played + 1,
            wins = save.wins + if (win) 1 else 0,
            draws = save.draws + if (draw) 1 else 0,
            losses = save.losses + if (!win && !draw) 1 else 0,
            goalsFor = save.goalsFor + scored,
            goalsAgainst = save.goalsAgainst + conceded,
            points = save.points + if (win) 3 else if (draw) 1 else 0
        )
        return if (completed.played >= 30) completed.copy(season = completed.season + 1, week = 1, played = 0,
            wins = 0, draws = 0, losses = 0, goalsFor = 0, goalsAgainst = 0, points = 0,
            budget = completed.budget + completed.points * 100_000L) else completed
    }
}

class MasterLeagueActivity : Activity() {
    private lateinit var root: LinearLayout
    private var career: MasterLeagueSave? = null
    private var status: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        career = MasterLeagueStore.load(this)
        render()
    }

    private fun render() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
            setBackgroundColor(0xff071426.toInt())
        }
        root.addView(label("MASTER LEAGUE", 28f, 0xffffffff.toInt()))
        root.addView(label("OFFLINE CAREER • SEASON 2026/27", 13f, 0xff75c7ff.toInt()))
        val current = career
        if (current == null) {
            root.addView(label("CHOOSE YOUR CLUB", 16f, 0xffffffff.toInt()))
            val clubs = TeamRosterCatalog2027.all
            val spinner = Spinner(this)
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, clubs.map { it.nameEn })
            root.addView(spinner, params())
            root.addView(action("START NEW CAREER") {
                val club = clubs.getOrNull(spinner.selectedItemPosition) ?: return@action
                career = MasterLeagueSave(clubId = club.id)
                MasterLeagueStore.save(this, career!!)
                render()
            })
        } else {
            val club = TeamRosterCatalog2027.find(current.clubId)
            root.addView(label(club?.nameEn ?: current.clubId, 22f, 0xffffffff.toInt()))
            root.addView(label("SEASON ${current.season}/${current.season + 1}   WEEK ${current.week}", 16f, 0xff75c7ff.toInt()))
            root.addView(label("P  ${current.played}     W  ${current.wins}     D  ${current.draws}     L  ${current.losses}", 16f, 0xffffffff.toInt()))
            root.addView(label("GF  ${current.goalsFor}     GA  ${current.goalsAgainst}     GD  ${current.goalDifference}     PTS  ${current.points}", 16f, 0xffffffff.toInt()))
            root.addView(label("TRANSFER BUDGET: ${current.budget} IRT", 15f, 0xfffbbf24.toInt()))
            status = label("Career saved on this device.", 13f, 0xff94a3b8.toInt())
            root.addView(status)
            root.addView(action("SIMULATE NEXT LEAGUE FIXTURE") {
                val updated = MasterLeagueStore.simulateFixture(current, home = current.week % 2 == 1)
                career = updated
                MasterLeagueStore.save(this, updated)
                render()
            })
            root.addView(action("DELETE CAREER SAVE") {
                getSharedPreferences("master_league_offline", Context.MODE_PRIVATE).edit().clear().apply()
                career = null
                render()
            })
        }
        root.addView(action("BACK") { finish() })
        setContentView(root)
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        setPadding(dp(4), dp(7), dp(4), dp(7))
    }

    private fun action(value: String, click: () -> Unit) = Button(this).apply {
        text = value; setOnClickListener { click() }
        layoutParams = LinearLayout.LayoutParams(dp(300), dp(48)).apply { topMargin = dp(7) }
    }

    private fun params() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
