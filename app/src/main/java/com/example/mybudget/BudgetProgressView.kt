package com.example.mybudget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

class BudgetProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val backgroundPaint = Paint().apply {
        color = Color.LTGRAY
        style = Paint.Style.STROKE
        strokeWidth = 30f
        isAntiAlias = true
    }

    private val progressPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 30f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val centerTextPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.theme_text_primary)
        textSize = 48f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
    }

    private val subTextPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.theme_text_secondary)
        textSize = 28f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    private var progress = 0f
    private var animatedProgress = 0f

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 100f)

        ValueAnimator.ofFloat(animatedProgress, progress).apply {
            duration = 800
            addUpdateListener {
                animatedProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val padding = 40f
        val rect = RectF(padding, padding, width - padding, height - padding)

        // background ring
        canvas.drawArc(rect, 0f, 360f, false, backgroundPaint)

        // dynamic ring color
        progressPaint.color = when {
            progress >= 100 -> Color.RED
            progress >= 80 -> Color.YELLOW
            else -> ContextCompat.getColor(context, R.color.premium_accent)
        }

        // animated progress arc
        canvas.drawArc(
            rect,
            -90f,
            360 * (animatedProgress / 100),
            false,
            progressPaint
        )

        // center percentage text
        val centerX = width / 2f
        val centerY = height / 2f

        val textY = centerY - (centerTextPaint.descent() + centerTextPaint.ascent()) / 2
        canvas.drawText("${animatedProgress.toInt()}%", centerX, textY, centerTextPaint)

        canvas.drawText(
            "Used",
            centerX,
            centerY + 40f,
            subTextPaint
        )
    }
}