package vn.mitool

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Giao diện tối, thẻ bo góc, nút màu – dựng bằng code cho gọn. */
object Ui {
    const val BG = 0xFF0B1120.toInt()
    const val CARD = 0xFF111827.toInt()
    const val STROKE = 0xFF243049.toInt()
    const val TEXT = 0xFFF1F5F9.toInt()
    const val SUB = 0xFF94A3B8.toInt()
    const val GOLD = 0xFFFBBF24.toInt()
    const val GREEN = 0xFF22C55E.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val ORANGE = 0xFFD97706.toInt()
    const val RED = 0xFFEF4444.toInt()
    const val TEAL = 0xFF0F766E.toInt()
    const val BLUE = 0xFF2563EB.toInt()
    const val PURPLE = 0xFF7C3AED.toInt()
    const val GRAY = 0xFF334155.toInt()

    private const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    private const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density + 0.5f).toInt()

    fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeW: Int = 0) =
        GradientDrawable().apply {
            setColor(color); cornerRadius = radius
            if (strokeW > 0) setStroke(strokeW, stroke)
        }

    /** Tạo trang: tiêu đề + vùng cuộn. Trả về cột để thêm nội dung. */
    fun page(a: Activity, title: String?): LinearLayout {
        val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        val header = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 8))
        }
        if (title == null) {
            header.addView(text(a, "MI TOOL ", 24f, TEXT, true))
            header.addView(text(a, "VN", 24f, GOLD, true))
        } else {
            header.addView(text(a, "‹  $title", 22f, TEXT, true).apply { setOnClickListener { a.finish() } })
        }
        root.addView(header)
        val scroll = ScrollView(a)
        val col = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(a, 16), 0, dp(a, 16), dp(a, 40))
        }
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        a.setContentView(root)
        return col
    }

    fun text(c: Context, s: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(c).apply {
            text = s; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    fun chip(c: Context, s: String) = text(c, s, 12f, GREEN, true).apply {
        background = rounded(0x1A22C55E, dp(c, 20).toFloat(), 0x8022C55E.toInt(), dp(c, 1))
        setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4))
        layoutParams = LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = dp(c, 6) }
    }

    /** Thẻ chức năng: icon + tiêu đề + nhãn xanh + mô tả. */
    fun card(c: Context, title: String, desc: String?, chips: List<String> = emptyList()): LinearLayout {
        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(CARD, dp(c, 24).toFloat(), STROKE, dp(c, 1))
            setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18))
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(c, 14) }
        }
        val head = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(text(c, title, 20f, TEXT, true), LinearLayout.LayoutParams(0, WRAP, 1f))
        chips.forEach { head.addView(chip(c, it)) }
        card.addView(head)
        if (desc != null) {
            card.addView(text(c, desc, 14.5f, SUB).apply {
                layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(c, 8) }
            })
        }
        return card
    }

    fun button(c: Context, s: String, color: Int, small: Boolean = false, onClick: () -> Unit) =
        text(c, s, if (small) 14f else 16f, WHITE, true).apply {
            gravity = Gravity.CENTER
            val v = if (small) 11 else 15
            setPadding(dp(c, 14), dp(c, v), dp(c, 14), dp(c, v))
            background = RippleDrawable(
                ColorStateList.valueOf(0x40FFFFFF),
                rounded(color, dp(c, 18).toFloat()), null
            )
            isClickable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(c, if (small) 8 else 12) }
        }
}
