package vn.mitool

import android.app.Application
import org.conscrypt.Conscrypt
import java.security.Security

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // Conscrypt cần cho bước ghép nối bằng mã (TLS 1.3)
        Security.insertProviderAt(Conscrypt.newProvider(), 1)
    }
}
