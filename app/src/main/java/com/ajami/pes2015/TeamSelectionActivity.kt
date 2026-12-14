package com.ajami.pes2015

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

/** English-language offline club selection for the Football 2027 prototype. */
class TeamSelectionActivity : Activity() {
    private lateinit var competitionSpinner: Spinner
    private lateinit var homeSpinner: Spinner
    private lateinit var awaySpinner: Spinner
    private var currentTeams = TeamRosterCatalog2027.uefaChampionsLeague

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(18), dp(24), dp(18))
            setBackgroundColor(0xff071426.toInt())
        }

        root.addView(TextView(this).apply {
            text = "FOOTBALL 2027"
            textSize = 28f
            setTextColor(0xffffffff.toInt())
            gravity = Gravity.CENTER
        }, matchWrap())
        root.addView(TextView(this).apply {
            text = "SELECT COMPETITION"
            textSize = 14f
            setTextColor(0xff75c7ff.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(6))
        }, matchWrap())

        competitionSpinner = Spinner(this)
        val competitions = listOf("UEFA Champions League", "Persian Gulf Pro League")
        competitionSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, competitions)
        root.addView(competitionSpinner, matchWrap())

        root.addView(fieldLabel("HOME TEAM"))
        homeSpinner = Spinner(this)
        root.addView(homeSpinner, matchWrap())

        root.addView(fieldLabel("AWAY TEAM"))
        awaySpinner = Spinner(this)
        root.addView(awaySpinner, matchWrap())

        competitionSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                currentTeams = if (position == 1) TeamRosterCatalog2027.iranianLeague else TeamRosterCatalog2027.uefaChampionsLeague
                refreshTeamSpinners()
            }
        }

        val masterLeague = Button(this).apply {
            text = "MASTER LEAGUE"
            textSize = 16f
            setOnClickListener {
                startActivity(Intent(this@TeamSelectionActivity, MasterLeagueActivity::class.java))
            }
        }
        root.addView(masterLeague, LinearLayout.LayoutParams(dp(220), dp(48)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(18)
        })

        val start = Button(this).apply {
            text = "KICK OFF"
            textSize = 18f
            setOnClickListener {
                val home = currentTeams.getOrNull(homeSpinner.selectedItemPosition) ?: return@setOnClickListener
                val away = currentTeams.getOrNull(awaySpinner.selectedItemPosition) ?: return@setOnClickListener
                if (home.id == away.id) {
                    android.widget.Toast.makeText(this@TeamSelectionActivity, "Choose two different teams", android.widget.Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val isIran = competitionSpinner.selectedItemPosition == 1
                startActivity(Intent(this@TeamSelectionActivity, MainActivity::class.java).apply {
                    putExtra("home_team_id", home.id)
                    putExtra("away_team_id", away.id)
                    putExtra("home_team_name", home.nameEn)
                    putExtra("away_team_name", away.nameEn)
                    putExtra("competition_id", if (isIran) "iran_persian_gulf" else "uefa_champions")
                    putExtra("competition_name", if (isIran) "PERSIAN GULF PRO LEAGUE" else "UEFA CHAMPIONS LEAGUE")
                })
            }
        }
        root.addView(start, LinearLayout.LayoutParams(dp(220), dp(54)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(24)
        })
        setContentView(root)
        refreshTeamSpinners()
    }

    private fun refreshTeamSpinners() {
        val names = currentTeams.map { it.nameEn }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        homeSpinner.adapter = adapter
        awaySpinner.adapter = adapter
        if (currentTeams.size > 1) awaySpinner.setSelection(1)
    }

    private fun fieldLabel(value: String) = TextView(this).apply {
        text = value
        textSize = 13f
        setTextColor(0xffcbd5e1.toInt())
        setPadding(0, dp(18), 0, dp(4))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}