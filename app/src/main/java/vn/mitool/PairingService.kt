package vn.mitool

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import vn.mitool.adb.Adb
import vn.mitool.adb.AdbDiscovery
import vn.mitool.adb.AdbManager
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
        @Volatile var lastPort = -1

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, PairingService::class.java).setAction(ACTION_START))
        }
    }

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var discovery: AdbDiscovery? = null
    @Volatile private var port = -1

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
                    "Đang chờ mã ghép nối…",
                    "Trong Gỡ lỗi không dây, bấm \"Ghép nối thiết bị bằng mã ghép nối\".", false
                )
                if (Build.VERSION.SDK_INT >= 34)
                    startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                else startForeground(NID, n)
                startDiscovery()
            }
        }
        return START_NOT_STICKY
    }

    private fun startDiscovery() {
        discovery?.stop()
        discovery = AdbDiscovery(this, AdbDiscovery.PAIRING) { p ->
            lastPort = p
            if (p != port) {
                port = p
                main.post {
                    show("Đã thấy mã ghép nối ✓",
                        "Bấm \"Nhập mã\" bên dưới rồi gõ 6 số đang hiện trên màn hình.", true)
                }
            }
        }.also { it.start() }
    }

    private fun pair(code: String) {
        show("Đang ghép nối…", "Chờ vài giây", false)
        io.execute {
            val err: String? = try {
                val p = port
                if (p <= 0) throw Exception("Chưa thấy mã ghép nối. Hãy mở lại hộp thoại mã.")
                if (!AdbManager.get(this).pair("127.0.0.1", p, code)) throw Exception("Mã không đúng")
                try { Adb.connect(this) } catch (_: Exception) {}
                null
            } catch (e: Exception) { e.message ?: e.toString() }

            main.post {
                if (err == null) {
                    show("Ghép nối thành công ✓", "Quay lại Mi Tool VN để sử dụng.", false)
                    finish(false)
                } else {
                    show("Ghép nối lỗi", "$err\nBấm \"Nhập mã\" để thử lại.", true)
                }
            }
        }
    }

    private fun finish(removeNotification: Boolean) {
        discovery?.stop(); discovery = null
        stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    override fun onDestroy() { discovery?.stop(); io.shutdown(); super.onDestroy() }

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

    private fun build(title: String, text: String, withInput: Boolean): Notification {
        val icon = Icon.createWithResource(this, R.drawable.ic_bell)
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)

        if (withInput) {
            val ri = RemoteInput.Builder(KEY_CODE).setLabel("Mã ghép nối 6 số").build()
            val pi = PendingIntent.getService(
                this, 1, Intent(this, PairingService::class.java).setAction(ACTION_CODE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            b.addAction(Notification.Action.Builder(icon, "Nhập mã", pi).addRemoteInput(ri).build())
        }
        val stop = PendingIntent.getService(
            this, 2, Intent(this, PairingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        b.addAction(Notification.Action.Builder(icon, "Hủy", stop).build())
        return b.build()
    }
}
