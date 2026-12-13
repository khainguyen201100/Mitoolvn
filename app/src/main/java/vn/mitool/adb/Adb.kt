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
        val found = AdbDiscovery.find(ctx, AdbDiscovery.CONNECT, 6000) ?: throw Exception(
            "Không tìm thấy Gỡ lỗi không dây.\nHãy kết nối Wi‑Fi và bật Gỡ lỗi không dây rồi thử lại."
        )
        var last: Exception? = null
        for (host in listOf("127.0.0.1", found.first).distinct()) {
            try { if (m.connect(host, found.second)) return true } catch (e: Exception) { last = e }
        }
        throw Exception("Chưa ghép nối hoặc ghép nối đã hết hạn. Hãy bấm Ghép nối lại.\n(${last?.message})")
    }

    /** Ghép nối bằng mã 6 số. Thử cả 127.0.0.1 và địa chỉ Wi‑Fi của máy. */
    fun pair(ctx: Context, host: String, port: Int, code: String) {
        val m = AdbManager.get(ctx)
        var last: Exception? = null
        for (h in listOf("127.0.0.1", host).distinct()) {
            try {
                if (m.pair(h, port, code)) return
                throw Exception("Mã ghép nối không đúng")
            } catch (e: Exception) {
                last = e
                // Lỗi sai mã thì không thử địa chỉ khác
                if (e.message?.contains("ECONNREFUSED") != true) break
            }
        }
        throw last ?: Exception("Ghép nối thất bại")
    }

    /** Chạy 1 lệnh shell, trả về toàn bộ chữ in ra. */
    fun shell(ctx: Context, cmd: String): String {
        if (!connect(ctx)) throw Exception("Kết nối ADB thất bại")
        val stream = AdbManager.get(ctx).openStream("shell:$cmd")
        val out = java.io.ByteArrayOutputStream()
        try {
            val inp = stream.openInputStream()
            val buf = ByteArray(8192)
            while (true) {
                val n = try { inp.read(buf) } catch (e: java.io.IOException) {
                    // Lệnh chạy xong thì máy đóng luồng → coi như đã đọc hết
                    if (e.message?.contains("closed", true) == true) -1 else throw e
                }
                if (n < 0) break
                out.write(buf, 0, n)
            }
        } finally {
            try { stream.close() } catch (_: Exception) {}
        }
        return out.toString("UTF-8").trim()
    }
}
