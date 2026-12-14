package com.ajami.pes2015

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView

class MainActivity : Activity() {

    companion object {
        init {
            System.loadLibrary("pes2015_native")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pitch = FootballPitchView(this)
        var goals = 0
        val score = TextView(this).apply {
            text = "گل: 0"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(20, 10, 20, 10)
            setBackgroundColor(0x99000000.toInt())
        }
        pitch.onGoalScored = {
            goals += 1
            score.text = "گل: $goals"
        }
        val controls = TouchControlsView(
            context = this,
            onMove = { x, y -> pitch.setControlInput(x, y) },
            onKick = { pitch.shoot() },
            onPass = { pitch.pass() }
        )
        val hint = TextView(this).apply {
            text = "نمونه اولیه فوتبال آفلاین\nحرکت: جوی‌استیک | پاس: دکمه بالایی | شوت: دکمه پایینی"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(16, 12, 16, 12)
            setBackgroundColor(0x99000000.toInt())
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
        root.addView(score, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ))
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ))
        setContentView(root)
    }
}
