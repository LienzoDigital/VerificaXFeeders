package com.lienzodigital.verificadorxfeeders.di

import android.content.Context
import androidx.room.Room
import com.lienzodigital.verificadorxfeeders.data.local.AppDatabase
import com.lienzodigital.verificadorxfeeders.data.local.dao.SiteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "xfeeders_database"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideSiteDao(database: AppDatabase): SiteDao {
        return database.siteDao()
    }
}
