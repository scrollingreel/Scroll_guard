package com.scrollguard.core.data.database.model

import androidx.room.ColumnInfo
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Carrier data class for SQLite query aggregations grouped by platform.
 */
data class AppCountAggregate(
    @ColumnInfo(name = "app")
    val app: ShortVideoApp,

    @ColumnInfo(name = "count")
    val count: Int
)
