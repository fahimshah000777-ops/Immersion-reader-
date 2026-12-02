package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    SrsCardEntity::class,
    WordStatusEntity::class,
    AppPreferencesEntity::class,
    PassageCompletionEntity::class,
    EpisodeCompletionEntity::class,
    DailyActivityEntity::class,
    CustomPassageEntity::class,
    CustomEpisodeEntity::class,
    CachedTranslationEntity::class,
    StudyProgressEntity::class,
    GeneratedStudyItemEntity::class,
  ],
  version = 5,
  exportSchema = false,
)
abstract class ShioriDatabase : RoomDatabase() {
  abstract fun shioriDao(): ShioriDao

  companion object {
    @Volatile
    private var INSTANCE: ShioriDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `custom_passages` (
            `id` TEXT NOT NULL,
            `titleJp` TEXT NOT NULL,
            `rawText` TEXT NOT NULL,
            `createdAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `sourceContext` TEXT NOT NULL DEFAULT 'Starter Deck'")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `cardType` TEXT NOT NULL DEFAULT 'WORD'")
        db.execSQL("ALTER TABLE `app_preferences` ADD COLUMN `autoGraduateWordToKnown` INTEGER NOT NULL DEFAULT 1")
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `meaningBn` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `exampleSentenceBn` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `custom_passages` ADD COLUMN `sourceSeries` TEXT NOT NULL DEFAULT 'Custom Import'")
        db.execSQL("ALTER TABLE `custom_passages` ADD COLUMN `sourceUrl` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `app_preferences` ADD COLUMN `lastSavedAtEpochMs` INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `episode_completions` (
            `episodeId` TEXT NOT NULL,
            `watchedAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`episodeId`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `custom_episodes` (
            `id` TEXT NOT NULL,
            `titleJp` TEXT NOT NULL,
            `rawScript` TEXT NOT NULL,
            `sourceSeries` TEXT NOT NULL,
            `sourceUrl` TEXT NOT NULL,
            `createdAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `cached_translations` (
            `cacheKey` TEXT NOT NULL,
            `itemType` TEXT NOT NULL,
            `readingKana` TEXT NOT NULL,
            `partOfSpeech` TEXT NOT NULL,
            `pitchAccent` TEXT NOT NULL,
            `englishText` TEXT NOT NULL,
            `bengaliText` TEXT NOT NULL,
            `updatedAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`cacheKey`)
          )
          """.trimIndent(),
        )
      }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `studyItemId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `explanationEn` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `explanationBn` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `clueEn` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `srs_cards` ADD COLUMN `clueBn` TEXT NOT NULL DEFAULT ''")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `study_progress` (
            `itemId` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `jlptLevel` TEXT NOT NULL,
            `completedCount` INTEGER NOT NULL,
            `lastQuizCorrect` INTEGER NOT NULL,
            `masteryLevel` INTEGER NOT NULL,
            `updatedAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`itemId`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `generated_study_items` (
            `id` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `jlptLevel` TEXT NOT NULL,
            `unitTitle` TEXT NOT NULL,
            `payloadJson` TEXT NOT NULL,
            `createdAtEpochMs` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
      }
    }

    fun getInstance(context: Context): ShioriDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ShioriDatabase::class.java,
          "shiori_immersion.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
