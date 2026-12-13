package vn.mitool

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import vn.mitool.adb.Adb

class BloatActivity : BaseActivity() {
    private data class Row(val app: BloatApp, val box: CheckBox)
    private val rows = mutableListOf<Row>()
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = Ui.page(this, "App rác")
        val c = Ui.card(this, "Chọn app muốn tắt",
            "Chỉ hiện app có trên máy bạn. Tắt xong vẫn bật lại được bằng nút Khôi phục.")
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(list)
        c.addView(Ui.button(this, "Tắt app đã chọn", Ui.RED) { act(disable = true) })
        c.addView(Ui.button(this, "Khôi phục app đã chọn", Ui.GRAY, small = true) { act(disable = false) })
        col.addView(c)
        load()
    }

    private fun status(pkg: String): String? {
        return try {
            @Suppress("DEPRECATION")
            val ai = packageManager.getApplicationInfo(
                pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS
            )
            when {
                ai.flags and ApplicationInfo.FLAG_INSTALLED == 0 -> "đã gỡ"
                !ai.enabled -> "đã tắt"
                else -> "đang bật"
            }
        } catch (_: PackageManager.NameNotFoundException) { null }
    }

    private fun load() {
        list.removeAllViews(); rows.clear()
        for (app in Bloat.LIST) {
            val st = status(app.pkg) ?: continue
            val box = CheckBox(this).apply {
                text = "${app.name}  ·  $st\n${app.note}"
                textSize = 14.5f
                setTextColor(if (st == "đang bật") Ui.TEXT else Ui.SUB)
                buttonTintList = ColorStateList.valueOf(Ui.RED)
                setPadding(paddingLeft, Ui.dp(context, 6), 0, Ui.dp(context, 6))
            }
            list.addView(box); rows.add(Row(app, box))
        }
        if (rows.isEmpty()) list.addView(Ui.text(this, "Không tìm thấy app rác nào trên máy.", 14f, Ui.SUB))
    }

    private fun act(disable: Boolean) {
        val sel = rows.filter { it.box.isChecked }.map { it.app }
        if (sel.isEmpty()) { toast("Chưa chọn app nào"); return }
        runTask(if (disable) "Tắt app rác" else "Khôi phục", after = { load() }) {
            val sb = StringBuilder()
            for (a in sel) {
                val ok = if (disable) {
                    val out = Adb.shell(this, "pm disable-user --user 0 ${a.pkg} 2>&1")
                    if (out.contains("disabled-user")) true
                    else Adb.shell(this, "pm uninstall -k --user 0 ${a.pkg} 2>&1").contains("Success")
                } else {
                    Adb.shell(this, "cmd package install-existing ${a.pkg} 2>&1")
                    Adb.shell(this, "pm enable ${a.pkg} 2>&1")
                    true
                }
                sb.append(if (ok) "✅ " else "❌ ").append(a.name).append("\n")
            }
            sb.toString()
        }
    }
}
