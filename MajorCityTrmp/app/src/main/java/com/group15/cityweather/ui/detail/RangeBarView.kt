package com.group15.cityweather.ui.detail

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.group15.cityweather.R

/** 類似 iOS 天氣的溫度範圍條：灰底軌道上畫出該日最低~最高的銅色區段 */
class RangeBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFE6DA.toInt() }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var lo = 0f   // 0..1
    private var hi = 1f

    private val cold = ContextCompat.getColor(context, R.color.olive_deep)
    private val warm = ContextCompat.getColor(context, R.color.copper)

    fun setRange(min: Double, max: Double, globalMin: Double, globalMax: Double) {
        val span = (globalMax - globalMin).coerceAtLeast(1.0)
        lo = ((min - globalMin) / span).toFloat().coerceIn(0f, 1f)
        hi = ((max - globalMin) / span).toFloat().coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val r = height / 2f
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, r, r, track)
        var left = width * lo
        var right = width * hi
        if (right - left < height) {
            right = left + height
            if (right > width) { right = width.toFloat(); left = right - height }
        }
        rect.set(left, 0f, right, height.toFloat())
        fill.shader = LinearGradient(rect.left, 0f, rect.right, 0f, cold, warm, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, r, r, fill)
    }
}
