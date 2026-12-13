package vn.mitool

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import vn.mitool.adb.Adb
import vn.mitool.adb.AdbDiscovery

class MainActivity : BaseActivity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = Ui.page(this, null)

        // ── KẾT NỐI ──
        val c0 = Ui.card(this, "🔌 KẾT NỐI", "Làm 1 lần đầu: bật nhà phát triển → bật Gỡ lỗi không dây → ghép nối. Cần bật Wi‑Fi.", listOf("ADB"))
        status = Ui.text(this, "Đang kiểm tra…", 15f, Ui.SUB, true).apply { setPadding(0, Ui.dp(context, 10), 0, 0) }
        c0.addView(status)
        c0.addView(Ui.button(this, "1. Bật nhà phát triển", Ui.ORANGE) { openDevOptions() })
        c0.addView(Ui.button(this, "2. Ghép nối (hiện ô tím nhập mã)", Ui.BLUE) { startPairing() })
        c0.addView(Ui.button(this, "Kết nối lại", Ui.GRAY, small = true) { refresh() })
        col.addView(c0)

        // ── CẬP NHẬT ──
        val cu = Ui.card(this, "⬆️ CẬP NHẬT", "Phiên bản hiện tại: 1.${Updater.currentVersion(this)}")
        cu.addView(Ui.button(this, "Kiểm tra cập nhật", Ui.GREEN, small = true) { checkUpdate(true) })
        col.addView(cu)

        // ── VIỆT HÓA ──
        val c1 = Ui.card(this, "🇻🇳 VIỆT HÓA", "Chuyển cả hệ thống sang Tiếng Việt, kể cả máy bản Trung Quốc.", listOf("Ngôn ngữ", "Chủ đề"))
        c1.addView(Ui.button(this, "Chuyển sang Tiếng Việt", Ui.PURPLE) {
            confirm("Việt hóa", "Đổi ngôn ngữ hệ thống sang Tiếng Việt?") { setLocale("vi-VN") }
        })
        c1.addView(Ui.button(this, "Cài chủ đề tiếng Việt", Ui.PURPLE, small = true) { openTheme() })
        c1.addView(Ui.button(this, "Đổi lại English", Ui.GRAY, small = true) { setLocale("en-US") })
        c1.addView(Ui.button(this, "Đổi lại 中文", Ui.GRAY, small = true) { setLocale("zh-CN") })
        col.addView(c1)

        // ── THÔNG BÁO ──
        val c2 = Ui.card(this, "🔔 THÔNG BÁO", "Fix Zalo, Messenger… báo tin chậm hoặc không báo khi tắt màn hình.", listOf("Pin", "Chạy nền"))
        c2.addView(Ui.button(this, "Fix thông báo chậm", Ui.BLUE) {
            startActivity(Intent(this, NotifyFixActivity::class.java))
        })
        col.addView(c2)

        // ── APP RÁC ──
        val c3 = Ui.card(this, "🗑 APP RÁC", "Tắt app quảng cáo, thu thập dữ liệu của Xiaomi. Bật lại được.", listOf("Quảng cáo"))
        c3.addView(Ui.button(this, "Xóa/Tắt ứng dụng rác", Ui.RED) {
            startActivity(Intent(this, BloatActivity::class.java))
        })
        col.addView(c3)

        // ── TEST MÁY ──
        val c4 = Ui.card(this, "🔧 TEST MÁY", "Màn hình, cảm ứng, loa, rung, cảm biến.", listOf("Màn hình", "Cảm biến"))
        c4.addView(Ui.button(this, "Kiểm tra tính năng", Ui.ORANGE) {
            startActivity(Intent(this, TestActivity::class.java))
        })
        col.addView(c4)

        // ── HOÀN TẤT ──
        val c5 = Ui.card(this, "✅ HOÀN TẤT", "Làm xong hết thì tắt nhà phát triển và khởi động lại. Các thay đổi vẫn được giữ.")
        c5.addView(Ui.button(this, "Tắt nhà phát triển & khởi động lại", Ui.TEAL) {
            confirm("Hoàn tất", "Máy sẽ tắt Tùy chọn nhà phát triển và khởi động lại ngay.") {
                runTask("Hoàn tất") {
                    Adb.shell(this, "settings put global development_settings_enabled 0; svc power reboot || reboot")
                    "Đang khởi động lại…"
                }
            }
        })
        col.addView(c5)
    }

    private var checkedOnce = false
    override fun onResume() {
        super.onResume(); refresh()
        if (!checkedOnce) { checkedOnce = true; checkUpdate(false) }
    }

    // ── Cập nhật trong app ──
    private fun checkUpdate(manual: Boolean) {
        io.execute {
            val latest = Updater.latestVersion()
            val cur = Updater.currentVersion(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                when {
                    latest < 0 -> if (manual) toast("Không kiểm tra được. Kiểm tra mạng, hoặc kho GitHub chưa để Public.")
                    latest <= cur -> if (manual) toast("Bạn đang dùng bản mới nhất (1.$cur)")
                    else -> AlertDialog.Builder(this).setTitle("Có bản mới 1.$latest")
                        .setMessage("Bạn đang dùng bản 1.$cur. Cập nhật ngay?")
                        .setPositiveButton("Cập nhật") { _, _ -> doUpdate() }
                        .setNegativeButton("Để sau", null).show()
                }
            }
        }
    }

    private fun doUpdate() {
        if (!packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(this).setTitle("Cho phép cập nhật")
                .setMessage("Bật \"Cho phép từ nguồn này\" (Allow from this source) cho Mi Tool VN, rồi quay lại bấm Cập nhật. Chỉ cần làm 1 lần.")
                .setPositiveButton("Mở cài đặt") { _, _ ->
                    launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                }.show()
            return
        }
        val dlg = AlertDialog.Builder(this).setTitle("Đang tải bản mới")
            .setMessage("0%").setCancelable(false).show()
        io.execute {
            try {
                val f = Updater.download(this) { p -> runOnUiThread { dlg.setMessage("$p%") } }
                runOnUiThread { try { dlg.dismiss() } catch (_: Exception) {} }
                Updater.install(this, f)
            } catch (e: Exception) {
                runOnUiThread {
                    try { dlg.dismiss() } catch (_: Exception) {}
                    toast("Tải lỗi: ${e.message}")
                }
            }
        }
    }

    private fun refresh() {
        status.text = "Đang kiểm tra kết nối…"
        status.setTextColor(Ui.SUB)
        io.execute {
            val ok = try { Adb.connect(this) } catch (_: Exception) { false }
            runOnUiThread {
                status.text = if (ok) "✅ Đã kết nối – sẵn sàng dùng" else "❌ Chưa kết nối"
                status.setTextColor(if (ok) Ui.GREEN else Ui.RED)
            }
        }
    }

    // ── Kết nối ──
    private fun devEnabled() =
        Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1

    private fun openDevOptions() {
        if (devEnabled()) { toast("Nhà phát triển đã bật. Bấm \"2. Ghép nối\"."); return }
        AlertDialog.Builder(this).setTitle("Bật nhà phát triển")
            .setMessage("Trong trang sắp mở: bấm liên tục 7 lần vào \"Phiên bản HyperOS\" (hoặc \"Phiên bản OS\") đến khi hiện thông báo bạn đã là nhà phát triển. Sau đó quay lại app.")
            .setPositiveButton("Mở") { _, _ -> launch(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS), Intent(Settings.ACTION_SETTINGS)) }
            .show()
    }

    private fun openWirelessDebugging() {
        val i = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .putExtra(":settings:fragment_args_key", "toggle_adb_wireless")
        if (!launch(i, Intent(Settings.ACTION_SETTINGS))) toast("Không mở được Cài đặt")
    }

    private fun startPairing() {
        if (!devEnabled()) { openDevOptions(); return }
        if (!Settings.canDrawOverlays(this)) {
            AlertDialog.Builder(this).setTitle("Cho phép hiện ô nhập mã")
                .setMessage("App cần quyền \"Hiển thị trên ứng dụng khác\" (Display over other apps / 悬浮窗) để hiện ô nhập mã nổi trên màn hình Cài đặt.\n\nBật quyền cho Mi Tool VN rồi quay lại bấm \"2. Ghép nối\" lần nữa.")
                .setPositiveButton("Mở cài đặt quyền") { _, _ ->
                    launch(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                    )
                }.show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        PairingService.start(this)
        AlertDialog.Builder(this).setTitle("Ghép nối")
            .setMessage(
                "Một ô nhập mã màu tím sẽ nổi ở phía trên màn hình.\n\n" +
                "1. Bấm \"Mở Gỡ lỗi không dây\" bên dưới.\n" +
                "2. Bật Wireless debugging (nếu chưa bật) → bấm \"Pair device with pairing code\".\n" +
                "3. Nhớ 6 số đang hiện, gõ vào ô tím → bấm Ghép nối.\n\n" +
                "Không cần quay lại app trong lúc ghép nối."
            )
            .setPositiveButton("Mở Gỡ lỗi không dây") { _, _ -> openWirelessDebugging() }
            .show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Có hay không có quyền thông báo vẫn tiếp tục (ô nhập mã nổi không cần quyền này)
        if (Build.VERSION.SDK_INT >= 33) {
            PairingService.start(this)
            openWirelessDebugging()
        }
    }

    private fun manualPair() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(context, 22), Ui.dp(context, 8), Ui.dp(context, 22), 0)
        }
        val code = EditText(this).apply {
            hint = "Mã ghép nối 6 số"; inputType = InputType.TYPE_CLASS_NUMBER
        }
        val port = EditText(this).apply {
            hint = "Cổng (để trống = tự tìm)"; inputType = InputType.TYPE_CLASS_NUMBER
        }
        box.addView(code); box.addView(port)
        AlertDialog.Builder(this).setTitle("Nhập mã ghép nối")
            .setMessage(
                "Mở app này ở CỬA SỔ NỔI (đa nhiệm → nhấn giữ Mi Tool VN → Cửa sổ nổi), " +
                "để hộp mã trong Cài đặt vẫn mở phía sau.\n\n" +
                "Chỉ cần nhập 6 số. Ô cổng để trống, app tự tìm."
            )
            .setView(box)
            .setPositiveButton("Ghép nối") { _, _ ->
                val c = code.text.toString().trim()
                val typed = port.text.toString().toIntOrNull()
                if (c.length < 6) { toast("Nhập đủ 6 số"); return@setPositiveButton }
                runTask("Ghép nối", after = { refresh() }) {
                    val found = AdbDiscovery.find(this, AdbDiscovery.PAIRING, 8000)
                    val p = typed ?: found?.second
                        ?: throw Exception("Không thấy hộp mã ghép nối.\nHộp mã trong Cài đặt phải ĐANG MỞ phía sau cửa sổ nổi. Mở lại hộp mã rồi thử lại.")
                    try {
                        Adb.pair(this, found?.first ?: "127.0.0.1", p, c)
                    } catch (e: Exception) {
                        if (e.message?.contains("ECONNREFUSED") == true)
                            throw Exception("Hộp mã ghép nối đã bị đóng.\nMở lại hộp mã trong Cài đặt, rồi mở app này ở cửa sổ nổi và nhập mã mới.")
                        throw e
                    }
                    try { Adb.connect(this) } catch (_: Exception) {}
                    "✅ Ghép nối thành công!"
                }
            }
            .setNegativeButton("Hủy", null).show()
    }

    // ── Việt hóa ──
    private fun setLocale(tag: String) {
        runTask("Đổi ngôn ngữ") {
            val apk = applicationInfo.sourceDir
            // Hệ thống yêu cầu quyền "Sửa cài đặt hệ thống" (WRITE_SETTINGS) để đổi ngôn ngữ → cấp tạm cho shell
            val out = Adb.shell(this,
                "cmd appops set com.android.shell WRITE_SETTINGS allow 2>&1; " +
                "CLASSPATH=$apk app_process /system/bin vn.mitool.shell.LocaleSetter $tag 2>&1; " +
                "cmd appops set com.android.shell WRITE_SETTINGS default 2>&1")
            if (out.contains("OK $tag")) "✅ Đã đổi ngôn ngữ ($tag).\nNếu vài chỗ vẫn chưa đổi, hãy khởi động lại máy."
            else "❌ Không đổi được:\n$out"
        }
    }

    private fun openTheme() {
        if (Config.THEME_URL.isBlank()) { toast("Chưa cấu hình link chủ đề (Config.THEME_URL)"); return }
        if (!launch(Intent(Intent.ACTION_VIEW, Uri.parse(Config.THEME_URL)))) toast("Không mở được link chủ đề")
    }
}
