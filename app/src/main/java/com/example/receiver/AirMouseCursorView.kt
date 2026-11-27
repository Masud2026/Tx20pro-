package com.example.receiver

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

class AirMouseCursorView(context: Context) : View(context) {

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 229, 255)
        style = Paint.Style.FILL
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0, 229, 255)
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(6, 13, 31)
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeJoin = Paint.Join.ROUND
    }

    private val pointerPath = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val sizePx = (34f * resources.displayMetrics.density).toInt()
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        canvas.drawCircle(w * 0.25f, h * 0.25f, w * 0.22f, glowPaint)

        pointerPath.reset()
        pointerPath.moveTo(w * 0.14f, h * 0.10f)
        pointerPath.lineTo(w * 0.14f, h * 0.84f)
        pointerPath.lineTo(w * 0.38f, h * 0.64f)
        pointerPath.lineTo(w * 0.56f, h * 0.90f)
        pointerPath.lineTo(w * 0.70f, h * 0.82f)
        pointerPath.lineTo(w * 0.52f, h * 0.56f)
        pointerPath.lineTo(w * 0.82f, h * 0.52f)
        pointerPath.close()

        canvas.drawPath(pointerPath, fillPaint)
        canvas.drawPath(pointerPath, strokePaint)
    }
}
