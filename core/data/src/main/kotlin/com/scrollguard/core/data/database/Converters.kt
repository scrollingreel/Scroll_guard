package com.scrollguard.core.data.database

import androidx.room.TypeConverter
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Room type converters for domain enum mappings.
 */
class Converters {

    @TypeConverter
    fun fromShortVideoApp(app: ShortVideoApp): String = app.name

    @TypeConverter
    fun toShortVideoApp(value: String): ShortVideoApp = ShortVideoApp.valueOf(value)
}
