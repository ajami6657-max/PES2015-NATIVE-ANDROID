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
        val hint = TextView(this).apply {
            text = "نمونه اولیه زمین فوتبال سه‌بعدی‌نما\nبرای حرکت بازیکن، انگشت را روی زمین بکشید"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(20, 14, 20, 14)
            setBackgroundColor(0x99000000.toInt())
        }
        val root = FrameLayout(this)
        root.addView(pitch, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ))
        setContentView(root)
    }
}
