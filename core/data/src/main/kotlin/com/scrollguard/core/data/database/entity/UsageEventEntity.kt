package com.scrollguard.core.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Room entity representing the canonical log of confirmed short-video consumption events.
 *
 * Requirements & Invariants:
 * - [eventId]: Unique, opaque event identifier generated per confirmed item transition.
 *   Enforced by a SQLite UNIQUE index to ensure transactional idempotency.
 * - [app]: Supported platform identifier.
 * - [timestamp]: Immutable UTC epoch timestamp (in milliseconds).
 * - [dateKey]: Local calendar date key (e.g. "YYYY-MM-DD") assigned at the time of recording.
 *
 * Privacy Guarantees:
 * Stores strictly normalized metadata. Zero video URLs, titles, creator identities, captions,
 * comments, audio fingerprints, or raw accessibility text are ever stored.
 */
@Entity(
    tableName = "usage_events",
    indices = [
        Index(value = ["eventId"], unique = true),
        Index(value = ["dateKey", "app"]),
        Index(value = ["timestamp"])
    ]
)
data class UsageEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "eventId")
    val eventId: String,

    @ColumnInfo(name = "app")
    val app: ShortVideoApp,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "dateKey")
    val dateKey: String
)
