# ScrollGuard ProGuard / R8 Rules

# Preserve Hilt / Dagger generated entry points and modules
-keep,allowobfuscation,allowshrinking @androidx.annotation.Keep class *
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}

# Preserve Compose Runtime and Material 3 composables
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}

# Strip all debug/diagnostic Android Log & PrivacySafeLogger trace calls from release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int println(...);
}

-assumenosideeffects class com.scrollguard.android.accessibility.PrivacySafeLogger {
    public void logEvent(...);
    public void logLifecycle(...);
    public void logDiagnostic(...);
    public void logStructuralTrace(...);
}
