package com.andy.calc

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/**
 * 一个不依赖任何第三方库的最小计算器。
 * 界面全部用代码搭，方便在 CI 里零资源依赖地构建。
 */
class MainActivity : Activity() {

    private lateinit var display: TextView
    private lateinit var hint: TextView

    private var current = "0"      // 当前正在输入的数字
    private var stored: Double? = null
    private var op: Char? = null
    private var fresh = true       // 下一次输入是否覆盖当前值

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0E1116.toInt())
            setPadding(dp(18), dp(56), dp(18), dp(28))
        }

        hint = TextView(this).apply {
            text = ""
            setTextColor(0xFF7A8390.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            gravity = Gravity.END
            maxLines = 1
        }
        root.addView(hint, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        display = TextView(this).apply {
            text = "0"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 60f)
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            gravity = Gravity.END
            maxLines = 1
            setPadding(0, dp(8), 0, dp(20))
        }
        root.addView(display, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val rows = listOf(
            listOf("C", "±", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (label in row) {
                rowLayout.addView(
                    makeKey(label),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                        .apply { setMargins(dp(5), dp(5), dp(5), dp(5)) }
                )
            }
            root.addView(rowLayout, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.1f
            ))
        }

        setContentView(root)
        render()
    }

    private fun makeKey(label: String): Button {
        val orange = 0xFFFF9F0A.toInt()
        val bgColor = when {
            label == "=" -> orange
            label in listOf("÷", "×", "−", "+") -> orange
            label in listOf("C", "±", "%") -> 0xFF3A4048.toInt()
            else -> 0xFF1C2128.toInt()
        }
        val textColor = if (bgColor == orange) 0xFF1A1A1A.toInt() else Color.WHITE

        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 26f
            setTextColor(textColor)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, 0, 0, 0)
            stateListAnimator = null
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(22).toFloat()
            }
            setOnClickListener { onKey(label) }
        }
    }

    private fun onKey(k: String) {
        when {
            k.length == 1 && k[0] in '0'..'9' -> onDigit(k)
            k == "." -> onDot()
            k == "C" -> clearAll()
            k == "±" -> toggleSign()
            k == "%" -> percent()
            k == "⌫" -> backspace()
            k == "=" -> equals()
            else -> onOperator(k)
        }
    }

    private fun onDigit(d: String) {
        if (fresh) {
            current = d
            fresh = false
        } else {
            val digits = current.replace("-", "").replace(".", "")
            if (digits.length >= 12) return
            current = if (current == "0") d else current + d
        }
        render()
    }

    private fun onDot() {
        if (fresh) {
            current = "0."
            fresh = false
        } else if (!current.contains(".")) {
            current += "."
        }
        render()
    }

    private fun onOperator(symbol: String) {
        val c = when (symbol) {
            "÷" -> '/'
            "×" -> '*'
            "−" -> '-'
            else -> '+'
        }
        val value = current.toDoubleOrNull() ?: 0.0
        val pending = op
        if (pending != null && !fresh && stored != null) {
            val result = calculate(stored!!, value, pending)
            stored = result
            current = format(result)
        } else {
            stored = value
        }
        op = c
        fresh = true
        hint.text = "${format(stored ?: 0.0)} $symbol"
        render()
    }

    private fun equals() {
        val pending = op ?: return
        val left = stored ?: return
        val value = current.toDoubleOrNull() ?: 0.0
        val result = calculate(left, value, pending)
        current = format(result)
        stored = null
        op = null
        fresh = true
        hint.text = ""
        render()
    }

    private fun calculate(a: Double, b: Double, o: Char): Double = when (o) {
        '/' -> if (b == 0.0) Double.NaN else a / b
        '*' -> a * b
        '-' -> a - b
        else -> a + b
    }

    private fun clearAll() {
        current = "0"
        stored = null
        op = null
        fresh = true
        hint.text = ""
        render()
    }

    private fun backspace() {
        if (fresh) return
        current = when {
            current.length <= 1 -> "0"
            current.length == 2 && current.startsWith("-") -> "0"
            else -> current.dropLast(1)
        }
        if (current == "0") fresh = true
        render()
    }

    private fun toggleSign() {
        if (current == "0") return
        current = if (current.startsWith("-")) current.substring(1) else "-$current"
        render()
    }

    private fun percent() {
        val v = current.toDoubleOrNull() ?: 0.0
        current = format(v / 100.0)
        fresh = true
        render()
    }

    private fun render() {
        display.text = current
        val size = when {
            current.length > 12 -> 34f
            current.length > 9 -> 44f
            else -> 60f
        }
        display.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
    }

    private fun format(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "错误"
        if (v == 0.0) return "0"
        val abs = Math.abs(v)
        if (abs >= 1e12 || abs < 1e-9) {
            return String.format(Locale.US, "%.6e", v)
        }
        var s = String.format(Locale.US, "%.10f", v)
        if (s.contains(".")) {
            s = s.trimEnd('0').trimEnd('.')
        }
        return if (s == "-0") "0" else s
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("current", current)
        outState.putBoolean("fresh", fresh)
        outState.putString("op", op?.toString())
        outState.putDouble("stored", stored ?: Double.NaN)
        outState.putString("hint", hint.text.toString())
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        current = savedInstanceState.getString("current") ?: "0"
        fresh = savedInstanceState.getBoolean("fresh", true)
        val o = savedInstanceState.getString("op")
        op = o?.firstOrNull()
        val s = savedInstanceState.getDouble("stored", Double.NaN)
        stored = if (s.isNaN()) null else s
        hint.text = savedInstanceState.getString("hint") ?: ""
        render()
    }
}
