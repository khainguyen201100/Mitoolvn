package vn.mitool

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Tự kiểm tra, tải và cài bản mới từ GitHub Releases. */
object Updater {
    private const val BASE = "https://github.com/khainguyen201100/Mitoolvn/releases/download/latest/"

    fun currentVersion(ctx: Context): Long =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = true
        }

    /** Số bản mới nhất trên GitHub, -1 nếu không đọc được. */
    fun latestVersion(): Long = try {
        val c = open(BASE + "version.txt")
        if (c.responseCode != 200) -1 else c.inputStream.bufferedReader().readText().trim().toLong()
    } catch (_: Exception) { -1 }

    /** Tải APK, báo tiến độ 0..100. */
    fun download(ctx: Context, progress: (Int) -> Unit): File {
        val c = open(BASE + "MiToolVN.apk")
        if (c.responseCode != 200) throw Exception("Không tải được (mã ${c.responseCode})")
        val total = c.contentLengthLong
        val f = File(ctx.cacheDir, "update.apk")
        c.inputStream.use { inp ->
            f.outputStream().use { out ->
                val buf = ByteArray(64 * 1024); var done = 0L; var last = -1
                while (true) {
                    val n = inp.read(buf); if (n < 0) break
                    out.write(buf, 0, n); done += n
                    if (total > 0) { val p = (done * 100 / total).toInt(); if (p != last) { last = p; progress(p) } }
                }
            }
        }
        return f
    }

    /** Đưa APK cho trình cài của hệ thống. Máy sẽ hiện màn hình xác nhận "Cập nhật". */
    fun install(ctx: Context, apk: File) {
        val pi = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            s.openWrite("MiToolVN.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                s.fsync(out)
            }
            val pending = PendingIntent.getBroadcast(
                ctx, id, Intent(ctx, UpdateReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            s.commit(pending.intentSender)
        }
    }
}

class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { ctx.startActivity(confirm) } catch (_: Exception) {}
            }
            PackageInstaller.STATUS_SUCCESS -> {}
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "không rõ"
                Toast.makeText(ctx, "Cập nhật lỗi: $msg", Toast.LENGTH_LONG).show()
            }
        }
    }
}
