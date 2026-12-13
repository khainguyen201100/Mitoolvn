package vn.mitool

object Config {
    /**
     * Link chủ đề (theme) tiếng Việt của bạn.
     * Để trống thì nút "Cài chủ đề tiếng Việt" sẽ báo chưa cấu hình.
     * Ví dụ: "https://zhuti.xiaomi.com/detail/xxxxxxxx"
     */
    const val THEME_URL = ""

    /** App nhắn tin / mạng xã hội được chọn sẵn ở mục Fix thông báo. */
    val KNOWN_APPS = listOf(
        "com.zing.zalo",            // Zalo
        "com.facebook.orca",        // Messenger
        "com.facebook.katana",      // Facebook
        "org.telegram.messenger",   // Telegram
        "com.whatsapp",             // WhatsApp
        "com.viber.voip",           // Viber
        "com.instagram.android",    // Instagram
        "com.ss.android.ugc.trill", // TikTok
        "com.zhiliaoapp.musically", // TikTok
        "com.discord",              // Discord
        "com.google.android.gm",    // Gmail
        "com.microsoft.teams",      // Teams
        "com.shopee.vn",            // Shopee
        "com.lazada.android",       // Lazada
        "com.grabtaxi.passenger",   // Grab
        "com.mservice.momotransfer" // MoMo
    )
}
