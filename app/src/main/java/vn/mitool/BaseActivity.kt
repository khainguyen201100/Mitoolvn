package vn.mitool

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.widget.Toast
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

open class BaseActivity : Activity() {
    protected val io: ExecutorService = Executors.newSingleThreadExecutor()

    fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    fun confirm(title: String, msg: String, ok: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(msg)
            .setPositiveButton("Đồng ý") { _, _ -> ok() }
            .setNegativeButton("Hủy", null).show()
    }

    /** Chạy việc nặng ở nền, hiện "Đang chạy…" rồi hiện kết quả. */
    fun runTask(title: String, after: (() -> Unit)? = null, work: () -> String) {
        val dlg = AlertDialog.Builder(this).setTitle(title)
            .setMessage("Đang chạy, vui lòng chờ…").setCancelable(false).show()
        io.execute {
            val res = try { work() } catch (e: Exception) { "❌ Lỗi: ${e.message ?: e}" }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                try { dlg.dismiss() } catch (_: Exception) {}
                AlertDialog.Builder(this).setTitle(title).setMessage(res)
                    .setPositiveButton("OK", null).show()
                after?.invoke()
            }
        }
    }

    fun launch(i: Intent, fallback: Intent? = null): Boolean {
        return try { startActivity(i); true } catch (_: Exception) {
            if (fallback != null) try { startActivity(fallback); true } catch (_: Exception) { false } else false
        }
    }

    override fun onDestroy() { super.onDestroy(); io.shutdown() }
}
