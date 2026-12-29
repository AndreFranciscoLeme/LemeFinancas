package com.leme.financas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Int
)

class DonutChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var slices: List<DonutSlice> = emptyList()
    private var centerTitle: String = "R$ 0,00"
    private var centerSubtitle: String = "total do mês"

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textAlign = Paint.Align.CENTER
    }
    private val oval = RectF()

    fun setData(newSlices: List<DonutSlice>, totalText: String, subtitle: String = "total do mês") {
        slices = newSlices
        centerTitle = totalText
        centerSubtitle = subtitle
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return

        val stroke = size * 0.165f
        val pad = stroke / 2f + size * 0.04f
        val cx = width / 2f
        val cy = height / 2f
        val r = (size / 2f) - pad
        oval.set(cx - r, cy - r, cx + r, cy + r)
        arcPaint.strokeWidth = stroke

        val total = slices.sumOf { it.value }
        if (total <= 0.0) {
            arcPaint.color = Color.parseColor("#E2E8F0")
            canvas.drawArc(oval, 0f, 360f, false, arcPaint)
        } else {
            var startAngle = -90f
            val gap = if (slices.size > 1) 2.2f else 0f
            for (slice in slices) {
                val sweep = ((slice.value / total) * 360.0).toFloat()
                if (sweep > 0.5f) {
                    arcPaint.color = slice.color
                    canvas.drawArc(oval, startAngle, (sweep - gap).coerceAtLeast(1f), false, arcPaint)
                }
                startAngle += sweep
            }
        }

        titlePaint.textSize = size * 0.105f
        subPaint.textSize = size * 0.072f
        canvas.drawText(centerTitle, cx, cy + size * 0.01f, titlePaint)
        canvas.drawText(centerSubtitle, cx, cy + size * 0.10f, subPaint)
    }
}
