# Consumer Proguard rules for :core:data
# Preserve Room Database classes, Entities, TypeConverters, and persisted Enum constants
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep class com.scrollguard.core.data.database.entity.** { *; }
-keepclassmembers class * extends com.scrollguard.core.data.database.ScrollGuardDatabase { *; }
-keep class com.scrollguard.core.domain.model.ShortVideoApp { *; }
-keep class com.scrollguard.core.data.database.Converters { *; }
