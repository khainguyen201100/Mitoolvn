package vn.mitool.shell;

import android.content.res.Configuration;
import android.os.IBinder;
import android.os.LocaleList;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Chạy bằng app_process dưới quyền shell (qua ADB) để đổi ngôn ngữ hệ thống,
 * kể cả khi ROM không cho chọn ngôn ngữ đó trong Cài đặt.
 * Dùng: CLASSPATH=<apk> app_process /system/bin vn.mitool.shell.LocaleSetter vi-VN
 */
public class LocaleSetter {
    public static void main(String[] args) {
        String tag = args.length > 0 ? args[0] : "vi-VN";
        try {
            Locale locale = Locale.forLanguageTag(tag);
            Class<?> sm = Class.forName("android.os.ServiceManager");
            IBinder binder = (IBinder) sm.getMethod("getService", String.class).invoke(null, "activity");
            Class<?> stub = Class.forName("android.app.IActivityManager$Stub");
            Object am = stub.getMethod("asInterface", IBinder.class).invoke(null, binder);

            Configuration config = (Configuration) am.getClass().getMethod("getConfiguration").invoke(am);
            config.setLocales(new LocaleList(locale));
            try {
                Configuration.class.getField("userSetLocale").setBoolean(config, true);
            } catch (Throwable ignored) {
            }

            boolean done = false;
            try {
                Method m = am.getClass().getMethod("updatePersistentConfigurationWithAttribution",
                        Configuration.class, String.class, String.class);
                m.invoke(am, config, "com.android.shell", null);
                done = true;
            } catch (NoSuchMethodException ignored) {
            }
            if (!done) {
                am.getClass().getMethod("updatePersistentConfiguration", Configuration.class).invoke(am, config);
            }
            System.out.println("OK " + tag);
            System.exit(0);
        } catch (Throwable t) {
            if (t instanceof InvocationTargetException && t.getCause() != null) t = t.getCause();
            System.out.println("FAIL " + t);
            System.exit(1);
        }
    }
}
