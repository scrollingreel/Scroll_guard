package com.scrollguard.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.dao.DailyStatDao
import com.scrollguard.core.data.database.dao.StreakDao
import com.scrollguard.core.data.database.dao.UsageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val PREFERENCES_STORE_NAME = "scrollguard_preferences"

    @Provides
    @Singleton
    fun provideScrollGuardDatabase(
        @ApplicationContext context: Context
    ): ScrollGuardDatabase {
        return Room.databaseBuilder(
            context,
            ScrollGuardDatabase::class.java,
            ScrollGuardDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideUsageDao(database: ScrollGuardDatabase): UsageDao {
        return database.usageDao()
    }

    @Provides
    fun provideDailyStatDao(database: ScrollGuardDatabase): DailyStatDao {
        return database.dailyStatDao()
    }

    @Provides
    fun provideStreakDao(database: ScrollGuardDatabase): StreakDao {
        return database.streakDao()
    }

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile(PREFERENCES_STORE_NAME) }
        )
    }
}
