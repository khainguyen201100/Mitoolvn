package vn.mitool

/** Danh sách app rác của Xiaomi. Chỉ chọn app an toàn để tắt (có thể bật lại). */
data class BloatApp(val pkg: String, val name: String, val note: String)

object Bloat {
    val LIST = listOf(
        BloatApp("com.miui.systemAdSolution", "Quảng cáo hệ thống (MSA)", "Bản Trung Quốc – nguồn quảng cáo chính"),
        BloatApp("com.miui.msa.global", "Quảng cáo hệ thống (MSA)", "Bản Quốc tế – nguồn quảng cáo chính"),
        BloatApp("com.miui.analytics", "Analytics", "Thu thập dữ liệu sử dụng"),
        BloatApp("com.miui.daemon", "MIUI Daemon", "Thu thập dữ liệu chạy nền"),
        BloatApp("com.xiaomi.mipicks", "GetApps", "Kho app của Xiaomi, hay hiện quảng cáo"),
        BloatApp("com.miui.hybrid", "Ứng dụng nhanh", "Quick Apps, hay tự bật quảng cáo"),
        BloatApp("com.miui.yellowpage", "Trang vàng", "Danh bạ doanh nghiệp"),
        BloatApp("com.miui.bugreport", "Báo lỗi", "Gửi báo cáo lỗi về Xiaomi"),
        BloatApp("com.miui.newhome", "Tin tức", "Bản Trung Quốc"),
        BloatApp("com.miui.personalassistant", "Màn hình trợ lý", "Màn hình vuốt trái (bản Trung)"),
        BloatApp("com.mi.globalminusscreen", "App Vault", "Màn hình vuốt trái (bản Quốc tế)"),
        BloatApp("com.miui.voiceassist", "Trợ lý Xiao Ai", "Trợ lý giọng nói tiếng Trung"),
        BloatApp("com.xiaomi.gamecenter", "Game Center", "Trung tâm game (bản Trung)"),
        BloatApp("com.xiaomi.glgm", "Games", "Trung tâm game (bản Quốc tế)"),
        BloatApp("com.xiaomi.shop", "Mi Store", "Cửa hàng Xiaomi (bản Trung)"),
        BloatApp("com.miui.virtualsim", "Mi SIM ảo", "Dịch vụ SIM ảo (bản Trung)"),
        BloatApp("com.miui.video", "Mi Video", "Có thể dùng app xem video khác"),
        BloatApp("com.miui.videoplayer", "Mi Video", "Bản Quốc tế"),
        BloatApp("com.miui.player", "Mi Music", "Có thể dùng app nhạc khác"),
        BloatApp("com.android.browser", "Trình duyệt Mi", "Chỉ tắt nếu đã có Chrome")
    )
}
