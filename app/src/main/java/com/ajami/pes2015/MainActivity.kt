package com.ajami.pes2015

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private external fun nativeEngineStatus(): String

    companion object {
        init {
            System.loadLibrary("pes2015_native")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = TextView(this).apply {
            text = "PES 2015 — Native Android"
            textSize = 25f
            gravity = Gravity.CENTER
        }
        val status = TextView(this).apply {
            text = nativeEngineStatus()
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            addView(title)
            addView(status)
        }
        setContentView(layout)
    }
}
