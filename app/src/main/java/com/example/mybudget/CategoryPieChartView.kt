package com.example.mybudget

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class CategoryPieChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 60f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val colors = listOf(
        Color.parseColor("#4CAF50"),
        Color.parseColor("#FF9800"),
        Color.parseColor("#2196F3"),
        Color.parseColor("#E91E63"),
        Color.parseColor("#9C27B0")
    )

    private var categoryData: Map<String, Int> = emptyMap()

    fun setData(data: Map<String, Int>) {
        categoryData = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (categoryData.isEmpty()) return
        val total = categoryData.values.sum().toFloat()
        if (total == 0f) return
        var startAngle = -90f

        val padding = 80f
        val rect = RectF(
            padding,
            padding,
            width - padding,
            height - padding
        )

        categoryData.entries.forEachIndexed { index, entry ->
            val sweep = (entry.value / total) * 360f
            paint.color = colors[index % colors.size]
            canvas.drawArc(rect, startAngle, sweep, false, paint)
            startAngle += sweep
        }
    }
}