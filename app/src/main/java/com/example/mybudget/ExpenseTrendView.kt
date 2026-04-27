package com.example.mybudget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

class ExpenseTrendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val linePaint = Paint().apply {
        color = Color.parseColor("#4CAF50")
        strokeWidth = 8f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val pointPaint = Paint().apply {
        color = Color.parseColor("#4CAF50")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val axisPaint = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    private var dataPoints = listOf<Float>()
    private var animationProgress = 1f

    fun setData(points: List<Float>) {
        dataPoints = points

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1000
            addUpdateListener {
                animationProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (dataPoints.isEmpty()) return

        val padding = 50f
        val graphWidth = width - 2 * padding
        val graphHeight = height - 2 * padding
        val maxValue = dataPoints.maxOrNull() ?: 1f

        // X-axis
        canvas.drawLine(
            padding,
            height - padding,
            width - padding,
            height - padding,
            axisPaint
        )

        // Y-axis
        canvas.drawLine(
            padding,
            padding,
            padding,
            height - padding,
            axisPaint
        )

        val path = Path()

        dataPoints.forEachIndexed { index, value ->
            val x = padding + (index * graphWidth / max(1, dataPoints.size - 1))
            val y = height - padding - (value / maxValue) * graphHeight

            if (index == 0) path.moveTo(x, y)
            else path.lineTo(x, y)
        }

        // animate line drawing
        val pathMeasure = PathMeasure(path, false)
        val animatedPath = Path()
        pathMeasure.getSegment(
            0f,
            pathMeasure.length * animationProgress,
            animatedPath,
            true
        )

        canvas.drawPath(animatedPath, linePaint)

        // draw points
        dataPoints.forEachIndexed { index, value ->
            val x = padding + (index * graphWidth / max(1, dataPoints.size - 1))
            val y = height - padding - (value / maxValue) * graphHeight

            canvas.drawCircle(x, y, 10f, pointPaint)
        }
    }

    private fun max(a: Int, b: Int): Int = if (a > b) a else b
}