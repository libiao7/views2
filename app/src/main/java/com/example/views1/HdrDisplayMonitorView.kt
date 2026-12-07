package com.example.views1

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.Display
import android.widget.TextView
import java.util.Locale

/**
 * Live Android Display HDR diagnostics.
 *
 * The view samples the current window display while attached and stops
 * sampling automatically when detached.
 */
class HdrDisplayMonitorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : TextView(context, attrs, defStyleAttr) {

    private val handler = Handler(Looper.getMainLooper())
    private val refreshIntervalMs = 500L

    private val refreshTask = object : Runnable {
        override fun run() {
            refreshDisplayInfo()
            handler.postDelayed(this, refreshIntervalMs)
        }
    }

    init {
        setTextColor(Color.WHITE)
        textSize = 12f
        typeface = android.graphics.Typeface.MONOSPACE
        setPadding(dp(10), dp(8), dp(10), dp(8))
        setBackgroundColor(Color.argb(190, 0, 0, 0))
        elevation = dp(8).toFloat()
        includeFontPadding = true
        text = "HDR Display Inspector\n等待显示设备信息…"
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(refreshTask)
        refreshTask.run()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(refreshTask)
        super.onDetachedFromWindow()
    }

    private fun refreshDisplayInfo() {
        val currentDisplay = display
        if (currentDisplay == null) {
            text = "HDR Display Inspector\\nDisplay: null"
            return
        }

        val ratioAvailable = currentDisplay.isHdrSdrRatioAvailable
        val ratio = currentDisplay.hdrSdrRatio
        val highestRatio = currentDisplay.highestHdrSdrRatio
        val supportedHdrTypes = currentDisplay.hdrCapabilities?.supportedHdrTypes
            ?.joinToString(", ") { hdrTypeName(it) }
            ?.ifEmpty { "无" } ?: "不可用"

        text = buildString {
            appendLine("HDR Display Inspector")
            appendLine("Display: ${currentDisplay.name}")
            appendLine("Display ID: ${currentDisplay.displayId}")
            appendLine("isHdr: ${currentDisplay.isHdr}")
            appendLine("Supported HDR types: $supportedHdrTypes")
            appendLine("isHdrSdrRatioAvailable: $ratioAvailable")
            appendLine(
                "getHdrSdrRatio(): " +
                    String.format(Locale.US, "%.3f", ratio)
            )
            appendLine(
                "getHighestHdrSdrRatio(): " +
                    String.format(Locale.US, "%.3f", highestRatio)
            )
            append("刷新间隔: ${refreshIntervalMs}ms")
        }
    }

    private fun hdrTypeName(type: Int): String = when (type) {
        Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
        Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
        Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
        Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
        else -> "Unknown($type)"
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
