package com.ajami.pes2015

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView

/** Native, offline game-plan editor with formation and team-instruction controls. */
object GamePlanDialog {
    fun show(
        context: Context,
        current: GamePlanSettings,
        onApply: (GamePlanSettings) -> Unit
    ) {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(8))
        }
        val scroll = ScrollView(context).apply {
            addView(content)
            isFillViewport = true
        }

        fun heading(text: String) {
            content.addView(TextView(context).apply {
                this.text = text
                textSize = 15f
                setTextColor(Color.rgb(30, 65, 48))
                setPadding(0, dp(12), 0, dp(4))
            })
        }

        fun spinner(title: String, options: List<String>, selected: Int): Spinner {
            heading(title)
            return Spinner(context).also { view ->
                view.adapter = ArrayAdapter(
                    context,
                    android.R.layout.simple_spinner_dropdown_item,
                    options
                )
                view.setSelection(selected.coerceIn(options.indices))
                content.addView(view, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(48)
                ))
            }
        }

        fun slider(title: String, initial: Int): SeekBar {
            val label = TextView(context).apply {
                textSize = 14f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(10), 0, 0)
            }
            val seek = SeekBar(context).apply {
                max = 10
                progress = initial.coerceIn(0, 10)
            }
            fun refresh(value: Int) {
                label.text = "$title: $value از ۱۰"
            }
            refresh(seek.progress)
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    refresh(value)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) = Unit
                override fun onStopTrackingTouch(bar: SeekBar?) = Unit
            })
            content.addView(label)
            content.addView(seek, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(42)
            ))
            return seek
        }

        heading("چیدمان ۱۱ نفره | بازیکنان را روی زمین جابه‌جا کنید")
        val editor = GamePlanPitchEditor(context, current.customPositions).apply {
            minimumHeight = dp(230)
        }
        content.addView(editor, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(250)
        ))

        val formation = spinner(
            "آرایش تیم",
            GamePlanPresets.formations.map { it.name },
            current.formationIndex
        )
        val buildUp = spinner("سبک حمله و بازی‌سازی", GamePlanPresets.buildUpStyles, current.buildUpIndex)
        val pressing = spinner("سبک دفاع و پرس", GamePlanPresets.pressingStyles, current.pressingIndex)
        val attack = slider("میزان هجومی بودن", current.attackLevel)
        val defensiveLine = slider("ارتفاع خط دفاع", current.defensiveLine)
        val support = slider("فاصله حمایت هم‌تیمی‌ها", current.supportRange)
        val compactness = slider("فشردگی تیم", current.compactness)

        heading("تغییرات پس از زدن «اعمال» در بازی آفلاین فعال می‌شوند.")
        AlertDialog.Builder(context)
            .setTitle("Game Plan | برنامه بازی")
            .setView(scroll)
            .setNegativeButton("انصراف", null)
            .setPositiveButton("اعمال برنامه") { _, _ ->
                onApply(
                    GamePlanSettings(
                        formationIndex = formation.selectedItemPosition,
                        attackLevel = attack.progress,
                        defensiveLine = defensiveLine.progress,
                        supportRange = support.progress,
                        compactness = compactness.progress,
                        buildUpIndex = buildUp.selectedItemPosition,
                        pressingIndex = pressing.selectedItemPosition,
                        customPositions = editor.result()
                    )
                )
            }
            .show()
    }
}
