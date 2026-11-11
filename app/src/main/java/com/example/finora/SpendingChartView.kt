
package com.example.finora

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class SpendingChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(54, 214, 165)
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(129, 144, 170)
        textSize = 11f * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }

    private val values = floatArrayOf(0.35f, 0.55f, 0.42f, 0.78f, 0.60f, 0.90f, 0.48f)
    private val days = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val chartWidth = width.toFloat()
        val chartHeight = height.toFloat()
        val labelHeight = 24f * resources.displayMetrics.density
        val topSpace = 8f * resources.displayMetrics.density
        val bottomSpace = chartHeight - labelHeight
        val barWidth = chartWidth / 14f
        val gap = chartWidth / 14f

        for (i in values.indices) {
            val centerX = gap + i * (barWidth + gap) + barWidth / 2f
            val barHeight = (bottomSpace - topSpace) * values[i]

            val rect = RectF(
                centerX - barWidth / 2f,
                bottomSpace - barHeight,
                centerX + barWidth / 2f,
                bottomSpace
            )

            canvas.drawRoundRect(rect, 12f, 12f, barPaint)

            canvas.drawText(
                days[i],
                centerX,
                chartHeight - 3f * resources.displayMetrics.density,
                labelPaint
            )
        }
    }
}
