package com.ajami.pes2015

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot

/** Draggable 11-player tactical board. Coordinates are normalized to the pitch. */
class GamePlanPitchEditor(context: Context, initial: List<Pair<Float, Float>>) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val positions = (if (initial.size == 11) initial else defaultPositions()).toMutableList()
    private var selected = -1
    private val labels = listOf("GK", "RB", "CB", "CB", "LB", "DM", "CM", "AM", "RW", "CF", "LW")

    fun result(): List<Pair<Float, Float>> = positions.toList()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val field = RectF(12f, 12f, width - 12f, height - 12f)
        paint.color = 0xff176b39.toInt()
        canvas.drawRoundRect(field, 12f, 12f, paint)
        paint.color = 0xffe8f5e9.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRect(field, paint)
        canvas.drawLine(field.centerX(), field.top, field.centerX(), field.bottom, paint)
        canvas.drawCircle(field.centerX(), field.centerY(), field.height() * 0.13f, paint)
        canvas.drawRect(field.left, field.centerY()-field.height()*0.22f, field.left+field.width()*0.16f, field.centerY()+field.height()*0.22f, paint)
        canvas.drawRect(field.right-field.width()*0.16f, field.centerY()-field.height()*0.22f, field.right, field.centerY()+field.height()*0.22f, paint)
        paint.style = Paint.Style.FILL
        positions.forEachIndexed { index, point ->
            val x = field.left + (point.first + 1f) * 0.5f * field.width()
            val y = field.centerY() - point.second * 0.5f * field.height()
            paint.color = if (index == selected) 0xffffc107.toInt() else 0xff1565c0.toInt()
            canvas.drawCircle(x, y, 15f, paint)
            paint.color = android.graphics.Color.WHITE
            paint.textSize = 10f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(labels[index], x, y + 3.5f, paint)
        }
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 12f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("بازیکنان را لمس کنید و روی زمین بکشید", field.centerX(), height - 2f, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val left = 12f
        val right = width - 12f
        val top = 12f
        val bottom = height - 12f
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val nearest = positions.indices.minByOrNull { i ->
                    val px = left + (positions[i].first + 1f) * 0.5f * (right-left)
                    val py = (top+bottom)*0.5f - positions[i].second * 0.5f * (bottom-top)
                    hypot((event.x-px).toDouble(), (event.y-py).toDouble())
                } ?: -1
                selected = nearest
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> if (selected >= 0) {
                val nx = (((event.x-left)/(right-left))*2f-1f).coerceIn(-0.94f,0.94f)
                val ny = (((top+bottom)*0.5f-event.y)/((bottom-top)*0.5f)).coerceIn(-0.90f,0.90f)
                positions[selected] = nx to ny
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                selected = -1
                invalidate()
                return true
            }
        }
        return true
    }

    companion object {
        fun defaultPositions() = listOf(
            0 to 0f, -0.62f to -0.72f, -0.72f to -0.24f, -0.72f to 0.24f, -0.62f to 0.72f,
            -0.18f to 0f, 0.02f to -0.42f, 0.22f to 0.38f, 0.55f to -0.70f, 0.78f to 0f, 0.55f to 0.70f
        ).map { it.first.toFloat() to it.second.toFloat() }
    }
}