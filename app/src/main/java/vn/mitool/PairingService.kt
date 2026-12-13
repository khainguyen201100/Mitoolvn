package vn.mitool

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.provider.Settings
import android.text.InputType
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import vn.mitool.adb.Adb
import vn.mitool.adb.AdbDiscovery
import java.util.concurrent.Executors

/**
 * Chạy nền trong lúc người dùng ở trang Gỡ lỗi không dây.
 * Tự tìm cổng ghép nối, hiện thông báo có ô "Nhập mã" để gõ 6 số
 * mà không phải rời khỏi trang Cài đặt (rời đi là mã bị hủy).
 */
class PairingService : Service() {
    companion object {
        private const val CHANNEL = "pairing"
        private const val NID = 7
        const val ACTION_START = "vn.mitool.START"
        const val ACTION_CODE = "vn.mitool.CODE"
        const val ACTION_STOP = "vn.mitool.STOP"
        const val KEY_CODE = "code"

        /** Cổng ghép nối tìm thấy gần nhất (để màn hình nhập tay tự điền). */

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, PairingService::class.java).setAction(ACTION_START))
        }
    }

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var discovery: AdbDiscovery? = null
    @Volatile private var port = -1
    @Volatile private var host = "127.0.0.1"
    private var overlay: View? = null
    private var overlayStatus: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        when (intent?.action) {
            ACTION_CODE -> {
                val code = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_CODE)?.toString()?.trim().orEmpty()
                if (code.isNotEmpty()) pair(code)
                else show("Chưa nhập mã", "Bấm \"Nhập mã\" và gõ 6 số", true)
            }
            ACTION_STOP -> finish(true)
            else -> {
                val n = build(
                    "Ghép nối Mi Tool VN",
                    "Bấm \"Pair device with pairing code\", rồi nhập 6 số vào ô bên dưới.", true
                )
                if (Build.VERSION.SDK_INT >= 34)
                    startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                else startForeground(NID, n)
                startDiscovery()
                showOverlay()
            }
        }
        return START_NOT_STICKY
    }

    private fun startDiscovery() {
        discovery?.stop()
        discovery = AdbDiscovery(this, AdbDiscovery.PAIRING) { h, p ->
            host = h
            if (p != port) {
                port = p
                main.post {
                    setStatus("✓ Đã thấy hộp mã (cổng $p). Gõ 6 số rồi bấm Ghép nối.", Ui.GREEN)
                    show("Đã thấy mã ghép nối ✓",
                        "Bấm \"Nhập mã\" bên dưới rồi gõ 6 số đang hiện trên màn hình.", true)
                }
            }
        }.also { it.start() }
    }

    private fun pair(code: String, manual: Pair<String, Int>? = null) {
        setStatus("Đang ghép nối…", Ui.SUB)
        show("Đang ghép nối…", "Chờ vài giây", false)
        io.execute {
            val err: String? = try {
                // Tìm lại cổng mới nhất ngay lúc bấm, tránh dùng cổng của hộp mã cũ đã đóng
                if (manual != null) { host = manual.first; port = manual.second }
                else AdbDiscovery.find(this, AdbDiscovery.PAIRING, 4000)?.let { host = it.first; port = it.second }
                val p = port
                if (p <= 0) throw Exception("Chưa thấy hộp mã. Bấm \"Pair device with pairing code\" trong Cài đặt trước.")
                Adb.pair(this, host, p, code)
                try { Adb.connect(this) } catch (_: Exception) {}
                null
            } catch (e: Exception) {
                if (e.message?.contains("ECONNREFUSED") == true)
                    "Hộp mã đã bị đóng (do mở đa nhiệm hoặc chuyển app). Bấm Pair device with pairing code lại, nhập MÃ MỚI, không rời màn hình Cài đặt."
                else e.message ?: e.toString()
            }

            main.post {
                if (err == null) {
                    setStatus("✅ Ghép nối thành công! Quay lại Mi Tool VN để dùng.", Ui.GREEN)
                    show("Ghép nối thành công ✓", "Quay lại Mi Tool VN để sử dụng.", false)
                    main.postDelayed({ finish(false) }, 2500)
                } else {
                    setStatus("❌ $err", Ui.RED)
                    show("Ghép nối lỗi", "$err\nBấm \"Nhập mã\" để thử lại.", true)
                }
            }
        }
    }

    private fun finish(removeNotification: Boolean) {
        removeOverlay()
        discovery?.stop(); discovery = null
        stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    override fun onDestroy() { removeOverlay(); discovery?.stop(); io.shutdown(); super.onDestroy() }

    // ── Ô nhập mã nổi trên màn hình Cài đặt (không làm đóng hộp mã) ──
    private fun showOverlay() {
        if (overlay != null || !Settings.canDrawOverlays(this)) return
        val c = ContextThemeWrapper(this, R.style.AppTheme)
        val d = { v: Int -> Ui.dp(c, v) }
        val panel = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rounded(Ui.CARD, d(22).toFloat(), Ui.PURPLE, d(2))
            setPadding(d(18), d(14), d(18), d(16))
            elevation = d(12).toFloat()
        }
        panel.addView(Ui.text(c, "MI TOOL VN · Nhập mã ghép nối", 16f, Ui.GOLD, true))
        val status = Ui.text(c, "Bấm \"Pair device with pairing code\" bên dưới để hiện mã.", 14f, Ui.SUB).apply {
            setPadding(0, d(6), 0, d(6))
        }
        overlayStatus = status
        panel.addView(status)
        val input = EditText(c).apply {
            hint = "6 số"; inputType = InputType.TYPE_CLASS_NUMBER
            textSize = 22f; setTextColor(Ui.TEXT); setHintTextColor(Ui.SUB)
            gravity = Gravity.CENTER
        }
        panel.addView(input)
        val addr = EditText(c).apply {
            hint = "IP address & Port (vd 192.168.1.200:40513)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            textSize = 16f; setTextColor(Ui.TEXT); setHintTextColor(Ui.SUB)
            gravity = Gravity.CENTER
        }
        panel.addView(addr)
        panel.addView(Ui.text(c, "Nhập dòng IP address & Port trong hộp mã (để trống thì app tự tìm).", 12f, Ui.SUB))
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        val close = Ui.button(c, "Đóng", Ui.GRAY, small = true) { finish(true) }
        val go = Ui.button(c, "Ghép nối", Ui.PURPLE, small = true) {
            val code = input.text.toString().trim()
            val a = addr.text.toString().trim().replace(" ", "")
            val manual = if (a.isEmpty()) null else {
                val i = a.lastIndexOf(':')
                val port = if (i > 0) a.substring(i + 1).toIntOrNull() else a.toIntOrNull()
                val host = if (i > 0) a.substring(0, i) else "127.0.0.1"
                if (port == null) null else host to port
            }
            when {
                code.length < 6 -> setStatus("Nhập đủ 6 số", Ui.RED)
                a.isNotEmpty() && manual == null -> setStatus("Địa chỉ sai. Nhập dạng 192.168.1.200:40513", Ui.RED)
                else -> pair(code, manual)
            }
        }
        row.addView(close, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = d(8) })
        row.addView(go, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f))
        panel.addView(row)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            y = d(70)
            horizontalMargin = 0.03f
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }
        try {
            getSystemService(WindowManager::class.java).addView(panel, lp)
            overlay = panel
        } catch (_: Exception) {}
    }

    private fun setStatus(t: String, color: Int) {
        overlayStatus?.let { it.text = t; it.setTextColor(color) }
    }

    private fun removeOverlay() {
        overlay?.let { try { getSystemService(WindowManager::class.java).removeView(it) } catch (_: Exception) {} }
        overlay = null; overlayStatus = null
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Ghép nối", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    private fun show(title: String, text: String, withInput: Boolean) {
        getSystemService(NotificationManager::class.java).notify(NID, build(title, text, withInput))
    }

    /**
     * Thông báo dạng "tin nhắn có ô trả lời" để HyperOS hiện sẵn ô nhập mã
     * ngay trong thông báo (giống ô trả lời tin nhắn), không cần bấm mở rộng.
     */
    private fun build(title: String, text: String, withInput: Boolean): Notification {
        val icon = Icon.createWithResource(this, R.drawable.ic_bell)
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val me = Person.Builder().setName("Bạn").setKey("me").build()
        val tool = Person.Builder().setName("Mi Tool VN").setKey("tool")
            .setIcon(icon).build()
        val style = Notification.MessagingStyle(me)
            .setConversationTitle(title)
            .addMessage(text, System.currentTimeMillis(), tool)

        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(style)
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setContentIntent(openApp)
            .setOnlyAlertOnce(false)

        if (withInput) {
            val ri = RemoteInput.Builder(KEY_CODE).setLabel("Nhập mã ghép nối 6 số").build()
            val pi = PendingIntent.getService(
                this, 1, Intent(this, PairingService::class.java).setAction(ACTION_CODE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            b.addAction(
                Notification.Action.Builder(icon, "Nhập mã", pi)
                    .addRemoteInput(ri)
                    .setSemanticAction(Notification.Action.SEMANTIC_ACTION_REPLY)
                    .setAllowGeneratedReplies(false)
                    .build()
            )
        }
        return b.build()
    }
}
