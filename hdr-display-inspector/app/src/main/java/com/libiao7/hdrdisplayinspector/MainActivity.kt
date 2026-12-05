package com.libiao7.hdrdisplayinspector

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.Display
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private var latestReport: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xff101820.toInt()
        window.navigationBarColor = 0xff101820.toInt()
        buildShell()
        refreshReport()
    }

    private fun buildShell() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xff101820.toInt())
            isFillViewport = true
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)
    }

    private fun refreshReport() {
        content.removeAllViews()
        val displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        if (display == null) {
            addText("无法取得默认显示设备", 20f, 0xffff7777.toInt(), true)
            return
        }

        val hdr = display.hdrCapabilities
        val hdrTypes = if (Build.VERSION.SDK_INT >= 34) {
            display.mode.supportedHdrTypes
        } else {
            hdr?.supportedHdrTypes ?: intArrayOf()
        }
        val typeNames = hdrTypes.mapNotNull { type ->
            when (type) {
                Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                Display.HdrCapabilities.HDR_TYPE_HLG_PLUS -> "HLG+"
                else -> null
            }
        }.distinct()

        val maxLum = hdr?.desiredMaxLuminance ?: -1f
        val maxAvg = hdr?.desiredMaxAverageLuminance ?: -1f
        val minLum = hdr?.desiredMinLuminance ?: -1f
        val ratioAvailable = Build.VERSION.SDK_INT >= 34 && display.isHdrSdrRatioAvailable
        val ratio = if (ratioAvailable) display.hdrSdrRatio else null
        val highestRatio = if (Build.VERSION.SDK_INT >= 36 && ratioAvailable) {
            display.highestHdrSdrRatio
        } else null

        val brightness = try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        } catch (_: Exception) { -1 }
        val brightnessMode = try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
        } catch (_: Exception) { -1 }
        val brightnessModeText = when (brightnessMode) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC -> "自动"
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL -> "手动"
            else -> "未知/无法读取"
        }

        val report = buildString {
            appendLine("HDR Display Inspector")
            appendLine("时间：${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("设备：${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android：${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Build：${Build.DISPLAY}")
            appendLine("显示设备：${display.name}")
            appendLine("分辨率：${display.mode.physicalWidth} × ${display.mode.physicalHeight}")
            appendLine("刷新率：${display.refreshRate} Hz")
            appendLine("HDR 支持：${display.isHdr}")
            appendLine("HDR 类型：${typeNames.joinToString().ifBlank { "无/未报告" }}")
            appendLine("Desired Max Luminance：${formatNit(maxLum)}")
            appendLine("Desired Max Average Luminance：${formatNit(maxAvg)}")
            appendLine("Desired Min Luminance：${formatNit(minLum)}")
            appendLine("HDR/SDR Ratio Available：$ratioAvailable")
            appendLine("HDR/SDR Ratio：${ratio?.let { String.format(Locale.US, "%.3f", it) } ?: "API 不支持/不可用"}")
            appendLine("Highest HDR/SDR Ratio：${highestRatio?.let { String.format(Locale.US, "%.3f", it) } ?: "API 不支持/不可用"}")
            appendLine("系统亮度值：${if (brightness >= 0) "$brightness / 255" else "无法读取"}")
            appendLine("亮度模式：$brightnessModeText")
            appendLine()
            appendLine("说明：nit 数据来自 Android Display.HdrCapabilities，是系统向应用声明的显示目标亮度，不是仪器实测面板峰值。HDR/SDR Ratio 是系统当前色调映射比例。")
        }
        latestReport = report

        addText("HDR Display Inspector", 26f, 0xffffffff.toInt(), true)
        addText("检查 Android 向应用声明的 HDR 显示能力", 14f, 0xffaab7c4.toInt())
        addGap(20)
        addSection("设备信息")
        addValue("设备", "${Build.MANUFACTURER} ${Build.MODEL}")
        addValue("Android", "${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
        addValue("屏幕模式", "${display.mode.physicalWidth} × ${display.mode.physicalHeight} @ ${String.format(Locale.US, "%.2f", display.refreshRate)} Hz")
        addValue("显示设备", display.name)
        addGap(16)
        addSection("HDR 能力声明")
        addValue("是否支持 HDR", if (display.isHdr) "是" else "否")
        addValue("HDR 类型", typeNames.joinToString().ifBlank { "无 / 系统未报告" })
        addHeroValue("Desired Max Luminance", formatNit(maxLum), "系统声明的 HDR 内容峰值亮度")
        addValue("Desired Max Average Luminance", formatNit(maxAvg))
        addValue("Desired Min Luminance", formatNit(minLum))
        addGap(16)
        addSection("HDR 色调映射")
        addValue("Ratio 是否可用", if (ratioAvailable) "是" else "否")
        addHeroValue("当前 HDR / SDR Ratio", ratio?.let { String.format(Locale.US, "%.3f×", it) } ?: "不可用", "目标 HDR 峰值亮度 / SDR 白点亮度")
        addValue("最高 Ratio", highestRatio?.let { String.format(Locale.US, "%.3f×", it) } ?: "API 不支持 / 不可用")
        addGap(16)
        addSection("当前系统亮度")
        addValue("亮度设置值", if (brightness >= 0) "$brightness / 255" else "无法读取")
        addValue("亮度模式", brightnessModeText)
        addGap(18)
        val warning = if (maxLum <= 0f || maxLum == Display.HdrCapabilities.INVALID_LUMINANCE) {
            "注意：系统没有提供有效的 HDR 最大亮度值。"
        } else {
            "注意：这个数值是系统声明值，不等于实测峰值亮度，也不应直接与厂商宣传的局部峰值 nit 比较。"
        }
        addText(warning, 13f, 0xffffcc80.toInt())
        addGap(18)
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(makeButton("重新检测") { refreshReport() }, weighted())
        buttons.addView(makeButton("分享报告") {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "HDR Display Inspector 检测报告")
                putExtra(Intent.EXTRA_TEXT, latestReport)
            }
            startActivity(Intent.createChooser(send, "分享检测报告"))
        }, weighted())
        content.addView(buttons)
        addGap(16)
        addText("无网络权限 · 无需 Root · 不读取或修改系统配置", 12f, 0xff82909d.toInt())
    }

    private fun formatNit(value: Float): String =
        if (value == Display.HdrCapabilities.INVALID_LUMINANCE || value.isNaN() || value.isInfinite()) {
            "无效 / 未报告"
        } else String.format(Locale.US, "%.2f nit", value)

    private fun addSection(text: String) = addText(text, 17f, 0xff80cbc4.toInt(), true)
    private fun addGap(height: Int) {
        content.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }
    private fun addText(text: String, size: Float, color: Int, bold: Boolean = false) {
        content.addView(TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        })
    }
    private fun addValue(label: String, value: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(7), 0, dp(7))
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(0xff82909d.toInt())
        })
        row.addView(TextView(this).apply {
            text = value
            textSize = 16f
            setTextColor(0xfff1f5f9.toInt())
        })
        content.addView(row)
    }
    private fun addHeroValue(label: String, value: String, note: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xff1d303b.toInt())
        }
        box.addView(TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(0xffb0bec5.toInt())
        })
        box.addView(TextView(this).apply {
            text = value
            textSize = 25f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xff80cbc4.toInt())
        })
        box.addView(TextView(this).apply {
            text = note
            textSize = 11f
            setTextColor(0xffaab7c4.toInt())
        })
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(8)
        content.addView(box, lp)
    }
    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply { text = label; setOnClickListener { action() } }
    private fun weighted() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(4)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
