package vn.mitool.adb

import android.content.Context

/** Hàm tiện ích: kết nối và chạy lệnh shell với quyền ADB. */
object Adb {
    fun isConnected(ctx: Context): Boolean =
        try { AdbManager.get(ctx).isConnected } catch (_: Exception) { false }

    @Synchronized
    fun connect(ctx: Context): Boolean {
        val m = AdbManager.get(ctx)
        if (m.isConnected) return true
        val port = AdbDiscovery.findPort(ctx, AdbDiscovery.CONNECT, 6000)
        if (port <= 0) throw Exception(
            "Không tìm thấy Gỡ lỗi không dây.\nHãy kết nối Wi‑Fi và bật Gỡ lỗi không dây rồi thử lại."
        )
        try {
            return m.connect("127.0.0.1", port)
        } catch (e: Exception) {
            throw Exception("Chưa ghép nối hoặc ghép nối đã hết hạn. Hãy bấm Ghép nối lại.\n(${e.message})")
        }
    }

    /** Chạy 1 lệnh shell, trả về toàn bộ chữ in ra. */
    fun shell(ctx: Context, cmd: String): String {
        if (!connect(ctx)) throw Exception("Kết nối ADB thất bại")
        val stream = AdbManager.get(ctx).openStream("shell:$cmd")
        try {
            return stream.openInputStream().bufferedReader().readText().trim()
        } finally {
            try { stream.close() } catch (_: Exception) {}
        }
    }
}
