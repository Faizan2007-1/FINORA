
package com.example.finora

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import java.util.Locale
import kotlin.math.min

class SpendingChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density

    private val colors = intArrayOf(
        Color.rgb(54, 214, 165),
        Color.rgb(79, 172, 254),
        Color.rgb(170, 120, 255),
        Color.rgb(255, 174, 82),
        Color.rgb(255, 113, 133),
        Color.rgb(255, 211, 92)
    )

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }

    private val centerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(129, 144, 170)
        textSize = sp(10f)
        textAlign = Paint.Align.CENTER
    }

    private val centerAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = sp(15f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val categoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = sp(11f)
        isFakeBoldText = true
    }

    private val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(129, 144, 170)
        textSize = sp(9f)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var categoryNames = emptyList<String>()
    private var categoryAmounts = emptyList<Double>()
    private var totalAmount = 0.0

    fun updateCategoryData(
        labels: List<String>,
        amounts: List<Double>,
        total: Double
    ) {
        val count = minOf(labels.size, amounts.size)

        categoryNames = labels.take(count)
        categoryAmounts = amounts.take(count).map {
            it.coerceAtLeast(0.0)
        }

        totalAmount = total.coerceAtLeast(0.0)
        invalidate()
    }

    fun updateData(
        dayLabels: List<String>,
        dailyAmounts: List<Double>
    ) {
        updateCategoryData(
            dayLabels,
            dailyAmounts,
            dailyAmounts.sum()
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val chartWidth = width.toFloat()
        val chartHeight = height.toFloat()

        if (chartWidth <= 0f || chartHeight <= 0f) return

        if (categoryNames.isEmpty() || totalAmount <= 0.0) {
            drawEmptyState(canvas, chartWidth, chartHeight)
            return
        }

        val centerX = chartWidth * 0.29f
        val centerY = chartHeight * 0.50f

        // Increased donut size
        val radius = min(
            chartHeight * 0.40f,
            chartWidth * 0.21f
        )

        val strokeWidth = dp(19f)

        val chartRect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        var startAngle = -90f

        categoryAmounts.forEachIndexed { index, amount ->

            if (amount > 0.0) {
                val sweepAngle = (
                        amount / totalAmount * 360.0
                        ).toFloat()

                arcPaint.color = colors[index % colors.size]
                arcPaint.strokeWidth = strokeWidth

                canvas.drawArc(
                    chartRect,
                    startAngle,
                    sweepAngle,
                    false,
                    arcPaint
                )

                startAngle += sweepAngle
            }
        }

        // Center title
        canvas.drawText(
            "TOTAL",
            centerX,
            centerY - dp(5f),
            centerTitlePaint
        )

        // Automatically fit amount inside the donut
        val amountText = formatAmount(totalAmount)
        val innerWidth = radius * 2f - strokeWidth * 1.5f

        centerAmountPaint.textSize = sp(15f)

        val textWidth = centerAmountPaint.measureText(amountText)

        if (textWidth > innerWidth && textWidth > 0f) {
            centerAmountPaint.textSize =
                centerAmountPaint.textSize * (innerWidth / textWidth)
        }

        canvas.drawText(
            amountText,
            centerX,
            centerY + dp(15f),
            centerAmountPaint
        )

        // Category legend
        val legendX = chartWidth * 0.56f
        val startY = dp(17f)

        val rowHeight = (chartHeight - dp(24f)) /
                categoryNames.size.coerceAtLeast(1)

        categoryNames.forEachIndexed { index, name ->

            val y = startY + index * rowHeight

            dotPaint.color = colors[index % colors.size]

            canvas.drawCircle(
                legendX,
                y + dp(7f),
                dp(4f),
                dotPaint
            )

            canvas.drawText(
                name,
                legendX + dp(11f),
                y + dp(6f),
                categoryPaint
            )

            val amount = categoryAmounts[index]

            val percentage = if (totalAmount > 0.0) {
                amount / totalAmount * 100.0
            } else {
                0.0
            }

            canvas.drawText(
                "${formatCompact(amount)} · ${String.format(Locale.US, "%.0f%%", percentage)}",
                legendX + dp(11f),
                y + dp(21f),
                detailPaint
            )
        }
    }

    private fun drawEmptyState(
        canvas: Canvas,
        chartWidth: Float,
        chartHeight: Float
    ) {
        canvas.drawText(
            "No expense data yet",
            chartWidth / 2f,
            chartHeight / 2f,
            centerTitlePaint
        )
    }

    private fun formatAmount(amount: Double): String {
        return "Rs. " + String.format(
            Locale.US,
            "%,.0f",
            amount
        )
    }

    private fun formatCompact(amount: Double): String {
        return when {
            amount >= 1_000_000 ->
                String.format(Locale.US, "%.1fM", amount / 1_000_000)

            amount >= 1_000 ->
                String.format(Locale.US, "%.1fK", amount / 1_000)

            else ->
                String.format(Locale.US, "%.0f", amount)
        }
    }

    private fun dp(value: Float): Float {
        return value * density
    }

    private fun sp(value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            resources.displayMetrics
        )
    }
}
