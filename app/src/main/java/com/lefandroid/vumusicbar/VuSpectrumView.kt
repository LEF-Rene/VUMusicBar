package com.lefandroid.vumusicbar

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow

class VuSpectrumView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val barCount = 20
    private val barHeights = FloatArray(barCount) { 0f }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var hasFftActivity = false
    private var lastGradientHeight = -1
    private var dynamicCeiling = 35.0f

    private var cachedBitmap: Bitmap? = null
    private var cachedCanvas: Canvas? = null

    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(140, 255, 255, 255)
    }

    private val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(180, 0, 255, 120)
    }

    private fun ensureGradient(h: Int) {
        if (h > 0 && h != lastGradientHeight) {
            lastGradientHeight = h
            barPaint.shader = LinearGradient(
                0f, h.toFloat(), 0f, 0f,
                intArrayOf(
                    Color.rgb(0, 230, 118),   // Groen onder
                    Color.rgb(41, 121, 255),  // Blauw midden
                    Color.rgb(255, 23, 68)    // Rood boven
                ),
                floatArrayOf(0.0f, 0.5f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        ensureGradient(h)
    }

    fun updateFft(fft: ByteArray) {
        if (fft.size < 4) return
        val maxBin = ((fft.size / 2) - 1).coerceAtMost(150)
        val minBin = 1.0

        var musicBandSum = 0f
        var musicBandCount = 0
        for (bin in 2..90) {
            val idx = bin * 2
            if (idx + 1 < fft.size) {
                musicBandSum += hypot(fft[idx].toFloat(), fft[idx + 1].toFloat())
                musicBandCount++
            }
        }
        var ultraHighSum = 0f
        var ultraHighCount = 0
        val upperLimit = ((fft.size / 2) - 1).coerceAtMost(480)
        for (bin in 280 until upperLimit) {
            val idx = bin * 2
            if (idx + 1 < fft.size) {
                ultraHighSum += hypot(fft[idx].toFloat(), fft[idx + 1].toFloat())
                ultraHighCount++
            }
        }
        val musicAvg = if (musicBandCount > 0) musicBandSum / musicBandCount else 0f
        val ultraHighAvg = if (ultraHighCount > 0) ultraHighSum / ultraHighCount else 0f

        if (musicAvg < 1.1f || (ultraHighCount > 0 && ultraHighAvg > musicAvg * 0.48f)) {
            for (i in 0 until barCount) {
                barHeights[i] = max(0f, barHeights[i] - 0.16f)
            }
            return
        }

        val frameValues = FloatArray(barCount)
        var currentFrameMax = 0f
        var activeBins = 0

        for (i in 0 until barCount) {
            val startBin = (minBin * (maxBin / minBin).pow(i.toDouble() / barCount)).toInt()
            val endBin = max(
                startBin + 1,
                (minBin * (maxBin / minBin).pow((i + 1).toDouble() / barCount)).toInt()
            ).coerceAtMost(maxBin)

            var sum = 0f
            var count = 0
            for (bin in startBin until endBin) {
                val idx = bin * 2
                if (idx + 1 < fft.size) {
                    val rfk = fft[idx].toFloat()
                    val ifk = fft[idx + 1].toFloat()
                    sum += hypot(rfk, ifk)
                    count++
                }
            }
            val avg = if (count > 0) sum / count else 0f

            val positionFactor = i.toFloat() / (barCount - 1)
            val noiseFloor = 1.5f - (positionFactor * 1.1f)
            val cleanSignal = max(0f, avg - noiseFloor)

            if (cleanSignal > 0.05f) {
                activeBins++
            }

            val balanceMultiplier = 0.65f + (positionFactor.pow(1.3f) * 2.55f)
            val weighted = cleanSignal * balanceMultiplier
            frameValues[i] = weighted

            if (weighted > currentFrameMax) {
                currentFrameMax = weighted
            }
        }

        if (currentFrameMax > dynamicCeiling) {
            dynamicCeiling = currentFrameMax
        } else {
            dynamicCeiling = max(48.0f, dynamicCeiling * 0.996f)
        }

        for (i in 0 until barCount) {
            val ratio = (frameValues[i] / dynamicCeiling).coerceIn(0f, 1f)
            val shaped = ratio.pow(1.25f)

            if (shaped > barHeights[i]) {
                barHeights[i] = shaped
            } else {
                barHeights[i] = max(0f, barHeights[i] - 0.12f)
            }
        }

        if (activeBins > 0) {
            hasFftActivity = true
        }
    }

    fun updateWaveform(waveform: ByteArray) {
        if (hasFftActivity || waveform.isEmpty()) return
        val step = max(1, waveform.size / barCount)
        for (i in 0 until barCount) {
            val idx = i * step
            if (idx < waveform.size) {
                val rawAmp = abs((waveform[idx].toInt() and 0xFF) - 128)
                val cleanAmp = max(0, rawAmp - 3) / 128f
                val boosted = (cleanAmp * 6.0f).coerceIn(0f, 1f)
                if (boosted > barHeights[i]) {
                    barHeights[i] = boosted
                } else {
                    barHeights[i] = max(0f, barHeights[i] - 0.12f)
                }
            }
        }
    }

    fun renderToBitmap(targetWidth: Int, targetHeight: Int): Bitmap {
        val w = targetWidth.coerceAtLeast(100)
        val h = targetHeight.coerceAtLeast(40)
        var bmp = cachedBitmap
        if (bmp == null || bmp.width != w || bmp.height != h) {
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            cachedBitmap = bmp
            cachedCanvas = Canvas(bmp)
        }
        val canvas = cachedCanvas!!
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        drawSpectrum(canvas, w.toFloat(), h.toFloat())
        return bmp
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawSpectrum(canvas, width.toFloat(), height.toFloat())
    }

    private fun drawSpectrum(canvas: Canvas, w: Float, h: Float) {
        ensureGradient(h.toInt())
        val pad = 6f

        canvas.drawRoundRect(pad, pad, w - pad, h - pad, 14f, 14f, framePaint)

        val baseY = h - pad - 5f
        canvas.drawLine(pad + 5f, baseY, w - pad - 5f, baseY, baselinePaint)

        val innerWidth = w - (pad * 2) - 10f
        val maxBarHeight = baseY - (pad + 5f)
        val gap = 4f
        val barWidth = (innerWidth - (gap * (barCount - 1))) / barCount

        for (i in 0 until barCount) {
            val left = pad + 5f + i * (barWidth + gap)
            val right = left + barWidth
            val currentHeight = barHeights[i] * maxBarHeight
            if (currentHeight > 1f) {
                val top = baseY - currentHeight
                canvas.drawRoundRect(left, top, right, baseY - 2f, 4f, 4f, barPaint)
            }
        }
    }
}
