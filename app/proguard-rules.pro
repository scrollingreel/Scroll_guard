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

# Strip debug logging from release builds to preserve privacy
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
