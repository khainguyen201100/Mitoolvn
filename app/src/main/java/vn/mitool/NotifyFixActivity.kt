package vn.mitool

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.CheckBox
import android.widget.LinearLayout
import vn.mitool.adb.Adb

class NotifyFixActivity : BaseActivity() {
    private data class Item(val pkg: String, val label: String, val box: CheckBox)
    private val items = mutableListOf<Item>()
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = Ui.page(this, "Fix thông báo")

        val c = Ui.card(this, "Chọn app cần fix",
            "App nhắn tin đã được chọn sẵn. Tool sẽ: bỏ tối ưu pin, cho chạy nền, bật tự khởi chạy, cấp quyền thông báo.")
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        list.addView(Ui.text(this, "Đang tải danh sách app…", 14f, Ui.SUB))
        c.addView(list)
        c.addView(Ui.button(this, "Chọn tất cả / Bỏ chọn", Ui.GRAY, small = true) {
            val all = items.all { it.box.isChecked }
            items.forEach { it.box.isChecked = !all }
        })
        c.addView(Ui.button(this, "FIX THÔNG BÁO", Ui.BLUE) { fix() })
        col.addView(c)

        val g = Ui.card(this, "Bước cuối (làm tay)",
            "Mở đa nhiệm → nhấn giữ (hoặc kéo xuống) từng app như Zalo, Messenger → bấm biểu tượng ổ khóa.\n\n" +
            "Nếu vẫn chậm: bấm ⚙ cạnh app → Tiết kiệm pin → chọn \"Không hạn chế\".")
        col.addView(g)

        io.execute { loadApps() }
    }

    private fun loadApps() {
        val pm = packageManager
        val known = Config.KNOWN_APPS
        val apps = pm.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 && it.packageName != packageName }
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { it.packageName to pm.getApplicationLabel(it).toString() }
            .sortedWith(compareBy({ if (it.first in known) 0 else 1 }, { it.second.lowercase() }))

        runOnUiThread {
            list.removeAllViews()
            items.clear()
            for ((pkg, label) in apps) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                }
                val box = CheckBox(this).apply {
                    text = label; textSize = 15f; setTextColor(Ui.TEXT)
                    buttonTintList = ColorStateList.valueOf(Ui.BLUE)
                    isChecked = pkg in known
                }
                row.addView(box, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(Ui.text(this, "⚙", 20f, Ui.SUB).apply {
                    setPadding(Ui.dp(context, 14), Ui.dp(context, 6), Ui.dp(context, 6), Ui.dp(context, 6))
                    setOnClickListener { openBattery(pkg, label) }
                })
                list.addView(row)
                items.add(Item(pkg, label, box))
            }
        }
    }

    /** Mở trang Tiết kiệm pin của app (HyperOS), không được thì mở trang thông tin app. */
    private fun openBattery(pkg: String, label: String) {
        val miui = Intent().setComponent(
            ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
        ).putExtra("package_name", pkg).putExtra("package_label", label)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
        launch(miui, details)
    }

    private fun fix() {
        val sel = items.filter { it.box.isChecked }
        if (sel.isEmpty()) { toast("Chưa chọn app nào"); return }
        runTask("Fix thông báo") {
            val sb = StringBuilder()
            for (a in sel) {
                val p = a.pkg
                val idle = Adb.shell(this, "cmd deviceidle whitelist +$p 2>&1")
                Adb.shell(this, "cmd appops set $p RUN_IN_BACKGROUND allow 2>&1")
                Adb.shell(this, "cmd appops set $p RUN_ANY_IN_BACKGROUND allow 2>&1")
                // 10008 = quyền "Tự khởi chạy" riêng của Xiaomi
                val auto = Adb.shell(this, "cmd appops set $p 10008 allow 2>&1")
                Adb.shell(this, "pm grant $p android.permission.POST_NOTIFICATIONS 2>&1")
                Adb.shell(this, "am set-standby-bucket $p active 2>&1")

                val pinOk = idle.contains("Added", true) || idle.isBlank()
                val autoOk = auto.isBlank()
                sb.append(if (pinOk) "✅ " else "⚠️ ").append(a.label).append("\n")
                    .append("   Pin: ").append(if (pinOk) "không hạn chế" else "lỗi – bật tay bằng ⚙")
                    .append(" · Tự khởi chạy: ").append(if (autoOk) "bật" else "bật tay trong Cài đặt")
                    .append("\n")
            }
            sb.append("\nĐừng quên khóa app trong đa nhiệm (xem hướng dẫn bên dưới).")
            sb.toString()
        }
    }
}
