package vn.mitool.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Tìm cổng ADB của chính máy này qua mạng nội bộ (mDNS).
 * - PAIRING: cổng ghép nối (chỉ có khi đang mở hộp thoại "Ghép nối bằng mã")
 * - CONNECT: cổng kết nối (có khi Gỡ lỗi không dây đang bật)
 */
class AdbDiscovery(ctx: Context, private val type: String, private val onFound: (String, Int) -> Unit) {
    private val nsd = ctx.getSystemService(NsdManager::class.java)
    private var listener: NsdManager.DiscoveryListener? = null
    private val queue = ArrayDeque<NsdServiceInfo>()
    private var busy = false

    fun start() {
        val l = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, e: Int) {}
            override fun onStopDiscoveryFailed(t: String, e: Int) {}
            override fun onServiceLost(s: NsdServiceInfo) {}
            override fun onServiceFound(s: NsdServiceInfo) = enqueue(s)
        }
        listener = l
        nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, l)
    }

    fun stop() {
        listener?.let { try { nsd.stopServiceDiscovery(it) } catch (_: Exception) {} }
        listener = null
    }

    @Synchronized private fun enqueue(s: NsdServiceInfo) { queue.addLast(s); next() }

    @Synchronized private fun next() {
        if (busy) return
        val s = queue.removeFirstOrNull() ?: return
        busy = true
        @Suppress("DEPRECATION")
        nsd.resolveService(s, object : NsdManager.ResolveListener {
            override fun onResolveFailed(si: NsdServiceInfo, e: Int) = done()
            override fun onServiceResolved(si: NsdServiceInfo) {
                @Suppress("DEPRECATION") val host = si.host
                if (isLocal(host)) onFound(host!!.hostAddress ?: "127.0.0.1", si.port)
                done()
            }
        })
    }

    @Synchronized private fun done() { busy = false; next() }

    companion object {
        const val PAIRING = "_adb-tls-pairing._tcp"
        const val CONNECT = "_adb-tls-connect._tcp"

        /** Chỉ nhận dịch vụ của chính máy này, bỏ qua máy khác cùng Wi-Fi. */
        fun isLocal(addr: InetAddress?): Boolean {
            if (addr == null) return false
            if (addr.isLoopbackAddress) return true
            return try {
                NetworkInterface.getNetworkInterfaces().toList()
                    .flatMap { it.inetAddresses.toList() }
                    .any { it == addr }
            } catch (_: Exception) { false }
        }

        /** Chờ tìm cổng, trả về -1 nếu hết thời gian. */
        fun findPort(ctx: Context, type: String, timeoutMs: Long): Int = find(ctx, type, timeoutMs)?.second ?: -1

        /** Chờ tìm (địa chỉ, cổng), null nếu hết thời gian. */
        fun find(ctx: Context, type: String, timeoutMs: Long): Pair<String, Int>? {
            val latch = CountDownLatch(1)
            val res = AtomicReference<Pair<String, Int>?>(null)
            val d = AdbDiscovery(ctx, type) { h, p -> res.set(h to p); latch.countDown() }
            d.start()
            latch.await(timeoutMs, TimeUnit.MILLISECONDS)
            d.stop()
            return res.get()
        }
    }
}
