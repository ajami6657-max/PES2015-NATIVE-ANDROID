package com.ajami.pes2015

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class TouchControlsView(
    context: Context,
    private val onMove: (Float, Float) -> Unit,
    private val onKick: () -> Unit,
    private val onPass: () -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private val radius = 62f * density
    private val knobRadius = 25f * density
    private var stickX = 0f
    private var stickY = 0f
    private var activeStick = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = radius + 24f * density
        val cy = height - radius - 28f * density
        paint.color = 0x55333333
        canvas.drawCircle(cx, cy, radius, paint)
        paint.color = 0x99FFFFFF.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * density
        canvas.drawCircle(cx, cy, radius, paint)
        paint.style = Paint.Style.FILL
        paint.color = 0xBBFFFFFF.toInt()
        canvas.drawCircle(cx + stickX * radius * 0.62f, cy - stickY * radius * 0.62f, knobRadius, paint)

        val kickCx = width - radius - 30f * density
        val kickCy = height - radius - 30f * density
        val passCy = kickCy - radius * 1.48f
        paint.color = 0x885B4A12.toInt()
        canvas.drawCircle(kickCx, passCy, radius * 0.58f, paint)
        paint.color = 0xEEFFFFFF.toInt()
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 14f * density
        canvas.drawText("PASS", kickCx, passCy + 5f * density, paint)

        paint.color = 0x887B1515.toInt()
        canvas.drawCircle(kickCx, kickCy, radius * 0.72f, paint)
        paint.textSize = 15f * density
        canvas.drawText("SHOOT", kickCx, kickCy + 6f * density, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val leftCenterX = radius + 24f * density
        val leftCenterY = height - radius - 28f * density
        val rightCenterX = width - radius - 30f * density
        val rightCenterY = height - radius - 30f * density
        val passCenterY = rightCenterY - radius * 1.48f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (hypot(x - rightCenterX, y - passCenterY) <= radius * 0.68f) {
                    onPass()
                } else if (hypot(x - rightCenterX, y - rightCenterY) <= radius) {
                    onKick()
                } else if (x < width * 0.48f && y > height * 0.48f) {
                    activeStick = true
                    updateStick(x, y, leftCenterX, leftCenterY)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (activeStick) updateStick(x, y, leftCenterX, leftCenterY)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (activeStick) {
                    activeStick = false
                    stickX = 0f
                    stickY = 0f
                    onMove(0f, 0f)
                    invalidate()
                }
                return true
            }
        }
        return true
    }

    private fun updateStick(x: Float, y: Float, cx: Float, cy: Float) {
        var dx = (x - cx) / radius
        var dy = (cy - y) / radius
        val length = hypot(dx, dy)
        if (length > 1f) {
            dx /= length
            dy /= length
        }
        stickX = dx
        stickY = dy
        onMove(dx, dy)
        invalidate()
    }
}
