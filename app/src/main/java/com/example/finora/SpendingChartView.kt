
package com.example.finora

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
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
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            11f,
            resources.displayMetrics
        )
        textAlign = Paint.Align.CENTER
    }

    private var days = arrayOf(
        "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    )

    private var values = DoubleArray(7) { 0.0 }

    fun updateData(
        dayLabels: List<String>,
        dailyAmounts: List<Double>
    ) {
        val count = minOf(dayLabels.size, dailyAmounts.size, 7)

        days = Array(count) { dayLabels[it] }
        values = DoubleArray(count) { dailyAmounts[it].coerceAtLeast(0.0) }

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (values.isEmpty()) return

        val chartWidth = width.toFloat()
        val chartHeight = height.toFloat()

        val density = resources.displayMetrics.density
        val labelHeight = 24f * density
        val topSpace = 8f * density
        val bottomSpace = chartHeight - labelHeight

        val barWidth = chartWidth / (values.size * 2f)
        val gap = barWidth

        val maxValue = values.maxOrNull() ?: 0.0

        for (i in values.indices) {

            val centerX = gap / 2f +
                    i * (barWidth + gap) +
                    barWidth / 2f

            val barHeight = if (maxValue > 0.0) {
                ((bottomSpace - topSpace) *
                        (values[i] / maxValue)).toFloat()
            } else {
                0f
            }

            if (barHeight > 0f) {
                val rect = RectF(
                    centerX - barWidth / 2f,
                    bottomSpace - barHeight,
                    centerX + barWidth / 2f,
                    bottomSpace
                )

                canvas.drawRoundRect(
                    rect,
                    12f * density,
                    12f * density,
                    barPaint
                )
            }

            canvas.drawText(
                days[i],
                centerX,
                chartHeight - 3f * density,
                labelPaint
            )
        }
    }
}
