# --- JAudioTagger (рефлексия при чтении/записи тегов и обложек) ---
-keep class org.jaudiotagger.** { *; }
-keepclassmembers class org.jaudiotagger.** {
    <init>(...);
}
-dontwarn org.jaudiotagger.**
-dontwarn java.beans.**
-dontwarn javax.imageio.**

# --- Ktor Client (PollSender) и ServiceLoader ---
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-keepclassmembers class * implements io.ktor.client.HttpClientEngineContainer { *; }
-keepclassmembers class * implements io.ktor.client.plugins.HttpClientPlugin { *; }

# --- Kotlin Coroutines (ServiceLoader для Main / IO диспетчеров) ---
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# --- Компоненты приложения, динамическая смена иконки (AppIconManager) ---
-keep class sound.gplayeraudio.App { *; }
-keep class sound.gplayeraudio.MainActivity { *; }
-keep class sound.gplayeraudio.PlaybackService { *; }

# --- Enum-настройки (сохраняются по .name в SharedPreferences) ---
-keepclassmembers enum sound.gplayeraudio.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
