package com.aistudio.constitutionng.core.data.di

import android.content.Context
import androidx.room.Room
import com.aistudio.constitutionng.core.data.local.ConstitutionDao
import com.aistudio.constitutionng.core.data.local.ConstitutionDatabase
import com.aistudio.constitutionng.core.data.local.StudyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  @Provides
  @Singleton
  fun provideDatabase(@ApplicationContext context: Context): ConstitutionDatabase =
    Room.databaseBuilder(
      context,
      ConstitutionDatabase::class.java,
      "constitution_ng_v1.db",
    )
      .fallbackToDestructiveMigration(dropAllTables = true)
      .build()

  @Provides
  fun provideConstitutionDao(db: ConstitutionDatabase): ConstitutionDao = db.constitutionDao()

  @Provides
  fun provideStudyDao(db: ConstitutionDatabase): StudyDao = db.studyDao()
}
