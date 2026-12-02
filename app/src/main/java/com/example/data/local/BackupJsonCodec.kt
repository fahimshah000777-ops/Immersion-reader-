package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject

data class ShioriBackupSnapshot(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val exportedAtEpochMs: Long,
  val preferences: AppPreferencesEntity?,
  val srsCards: List<SrsCardEntity>,
  val wordStatuses: List<WordStatusEntity>,
  val passageCompletions: List<PassageCompletionEntity>,
  val episodeCompletions: List<EpisodeCompletionEntity>,
  val dailyActivity: List<DailyActivityEntity>,
  val customPassages: List<CustomPassageEntity>,
  val customEpisodes: List<CustomEpisodeEntity>,
  val cachedTranslations: List<CachedTranslationEntity>,
  val studyProgress: List<StudyProgressEntity> = emptyList(),
  val generatedStudyItems: List<GeneratedStudyItemEntity> = emptyList(),
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 3
  }
}

object BackupJsonCodec {

  fun encode(snapshot: ShioriBackupSnapshot): String {
    val root = JSONObject()
    root.put("app", "Shiori")
    root.put("schemaVersion", snapshot.schemaVersion)
    root.put("exportedAtEpochMs", snapshot.exportedAtEpochMs)

    snapshot.preferences?.let { p ->
      val prefsObj = JSONObject()
      prefsObj.put("activePassageId", p.activePassageId)
      prefsObj.put("activeEpisodeId", p.activeEpisodeId)
      prefsObj.put("showFurigana", p.showFurigana)
      prefsObj.put("showTranslation", p.showTranslation)
      prefsObj.put("highlightKnownStatus", p.highlightKnownStatus)
      prefsObj.put("hideImmersionSubs", p.hideImmersionSubs)
      prefsObj.put("dailyGoalReviews", p.dailyGoalReviews)
      prefsObj.put("streakDays", p.streakDays)
      prefsObj.put("totalImmersionMinutes", p.totalImmersionMinutes)
      prefsObj.put("seeded", p.seeded)
      prefsObj.put("autoGraduateWordToKnown", p.autoGraduateWordToKnown)
      prefsObj.put("lastSavedAtEpochMs", p.lastSavedAtEpochMs)
      root.put("preferences", prefsObj)
    }

    val cardsArr = JSONArray()
    snapshot.srsCards.forEach { c ->
      val o = JSONObject()
      o.put("id", c.id)
      o.put("wordSurface", c.wordSurface)
      o.put("readingKana", c.readingKana)
      o.put("meaning", c.meaning)
      o.put("meaningBn", c.meaningBn)
      o.put("pitchAccent", c.pitchAccent)
      o.put("jlptLevel", c.jlptLevel)
      o.put("partOfSpeech", c.partOfSpeech)
      o.put("exampleSentenceJp", c.exampleSentenceJp)
      o.put("exampleSentenceEn", c.exampleSentenceEn)
      o.put("exampleSentenceBn", c.exampleSentenceBn)
      o.put("sourceContext", c.sourceContext)
      o.put("cardType", c.cardType)
      o.put("isStarter", c.isStarter)
      o.put("easeFactor", c.easeFactor)
      o.put("intervalDays", c.intervalDays)
      o.put("repetitions", c.repetitions)
      o.put("dueAtEpochMs", c.dueAtEpochMs)
      if (c.lastReviewedAtEpochMs != null) {
        o.put("lastReviewedAtEpochMs", c.lastReviewedAtEpochMs)
      } else {
        o.put("lastReviewedAtEpochMs", JSONObject.NULL)
      }
      o.put("createdAtEpochMs", c.createdAtEpochMs)
      o.put("studyItemId", c.studyItemId)
      o.put("explanationEn", c.explanationEn)
      o.put("explanationBn", c.explanationBn)
      o.put("clueEn", c.clueEn)
      o.put("clueBn", c.clueBn)
      cardsArr.put(o)
    }
    root.put("srsCards", cardsArr)

    val statusesArr = JSONArray()
    snapshot.wordStatuses.forEach { w ->
      val o = JSONObject()
      o.put("wordKey", w.wordKey)
      o.put("surface", w.surface)
      o.put("status", w.status)
      o.put("updatedAtEpochMs", w.updatedAtEpochMs)
      statusesArr.put(o)
    }
    root.put("wordStatuses", statusesArr)

    val passageCompArr = JSONArray()
    snapshot.passageCompletions.forEach { pc ->
      val o = JSONObject()
      o.put("passageId", pc.passageId)
      o.put("completedAtEpochMs", pc.completedAtEpochMs)
      passageCompArr.put(o)
    }
    root.put("passageCompletions", passageCompArr)

    val epCompArr = JSONArray()
    snapshot.episodeCompletions.forEach { ec ->
      val o = JSONObject()
      o.put("episodeId", ec.episodeId)
      o.put("watchedAtEpochMs", ec.watchedAtEpochMs)
      epCompArr.put(o)
    }
    root.put("episodeCompletions", epCompArr)

    val activityArr = JSONArray()
    snapshot.dailyActivity.forEach { d ->
      val o = JSONObject()
      o.put("dateIso", d.dateIso)
      o.put("reviewsCompleted", d.reviewsCompleted)
      o.put("wordsMined", d.wordsMined)
      o.put("immersionMinutes", d.immersionMinutes)
      activityArr.put(o)
    }
    root.put("dailyActivity", activityArr)

    val customPassagesArr = JSONArray()
    snapshot.customPassages.forEach { cp ->
      val o = JSONObject()
      o.put("id", cp.id)
      o.put("titleJp", cp.titleJp)
      o.put("rawText", cp.rawText)
      o.put("sourceSeries", cp.sourceSeries)
      o.put("sourceUrl", cp.sourceUrl)
      o.put("createdAtEpochMs", cp.createdAtEpochMs)
      customPassagesArr.put(o)
    }
    root.put("customPassages", customPassagesArr)

    val customEpArr = JSONArray()
    snapshot.customEpisodes.forEach { ce ->
      val o = JSONObject()
      o.put("id", ce.id)
      o.put("titleJp", ce.titleJp)
      o.put("rawScript", ce.rawScript)
      o.put("sourceSeries", ce.sourceSeries)
      o.put("sourceUrl", ce.sourceUrl)
      o.put("createdAtEpochMs", ce.createdAtEpochMs)
      customEpArr.put(o)
    }
    root.put("customEpisodes", customEpArr)

    val cacheArr = JSONArray()
    snapshot.cachedTranslations.forEach { ct ->
      val o = JSONObject()
      o.put("cacheKey", ct.cacheKey)
      o.put("itemType", ct.itemType)
      o.put("readingKana", ct.readingKana)
      o.put("partOfSpeech", ct.partOfSpeech)
      o.put("pitchAccent", ct.pitchAccent)
      o.put("englishText", ct.englishText)
      o.put("bengaliText", ct.bengaliText)
      o.put("updatedAtEpochMs", ct.updatedAtEpochMs)
      cacheArr.put(o)
    }
    root.put("cachedTranslations", cacheArr)

    val progressArr = JSONArray()
    snapshot.studyProgress.forEach { sp ->
      val o = JSONObject()
      o.put("itemId", sp.itemId)
      o.put("category", sp.category)
      o.put("jlptLevel", sp.jlptLevel)
      o.put("completedCount", sp.completedCount)
      o.put("lastQuizCorrect", sp.lastQuizCorrect)
      o.put("masteryLevel", sp.masteryLevel)
      o.put("updatedAtEpochMs", sp.updatedAtEpochMs)
      progressArr.put(o)
    }
    root.put("studyProgress", progressArr)

    val generatedArr = JSONArray()
    snapshot.generatedStudyItems.forEach { gi ->
      val o = JSONObject()
      o.put("id", gi.id)
      o.put("category", gi.category)
      o.put("jlptLevel", gi.jlptLevel)
      o.put("unitTitle", gi.unitTitle)
      o.put("payloadJson", gi.payloadJson)
      o.put("createdAtEpochMs", gi.createdAtEpochMs)
      generatedArr.put(o)
    }
    root.put("generatedStudyItems", generatedArr)

    return root.toString(2)
  }

  fun decode(rawJson: String): ShioriBackupSnapshot {
    val root = JSONObject(rawJson)
    val version = root.optInt("schemaVersion", 1)
    val exportedAt = root.optLong("exportedAtEpochMs", System.currentTimeMillis())

    val prefs = root.optJSONObject("preferences")?.let { p ->
      AppPreferencesEntity(
        id = 1,
        activePassageId = p.optString("activePassageId", "hikidasu_reading_xuan"),
        activeEpisodeId = p.optString("activeEpisodeId", "hikidasu_xuan"),
        showFurigana = p.optBoolean("showFurigana", true),
        showTranslation = p.optBoolean("showTranslation", true),
        highlightKnownStatus = p.optBoolean("highlightKnownStatus", true),
        hideImmersionSubs = p.optBoolean("hideImmersionSubs", false),
        dailyGoalReviews = p.optInt("dailyGoalReviews", 15),
        streakDays = p.optInt("streakDays", 1),
        totalImmersionMinutes = p.optInt("totalImmersionMinutes", 0),
        seeded = p.optBoolean("seeded", true),
        autoGraduateWordToKnown = p.optBoolean("autoGraduateWordToKnown", true),
        lastSavedAtEpochMs = p.optLong("lastSavedAtEpochMs", exportedAt),
      )
    }

    val cards = mutableListOf<SrsCardEntity>()
    root.optJSONArray("srsCards")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        cards.add(
          SrsCardEntity(
            id = o.getString("id"),
            wordSurface = o.getString("wordSurface"),
            readingKana = o.optString("readingKana", ""),
            meaning = o.optString("meaning", ""),
            meaningBn = o.optString("meaningBn", ""),
            pitchAccent = o.optString("pitchAccent", "[0]"),
            jlptLevel = o.optString("jlptLevel", "N4"),
            partOfSpeech = o.optString("partOfSpeech", "Noun"),
            exampleSentenceJp = o.optString("exampleSentenceJp", ""),
            exampleSentenceEn = o.optString("exampleSentenceEn", ""),
            exampleSentenceBn = o.optString("exampleSentenceBn", ""),
            sourceContext = o.optString("sourceContext", "Backup Restore"),
            cardType = o.optString("cardType", "WORD"),
            isStarter = o.optBoolean("isStarter", false),
            easeFactor = o.optDouble("easeFactor", 2.5),
            intervalDays = o.optInt("intervalDays", 0),
            repetitions = o.optInt("repetitions", 0),
            dueAtEpochMs = o.optLong("dueAtEpochMs", exportedAt),
            lastReviewedAtEpochMs = if (o.isNull("lastReviewedAtEpochMs")) null else o.optLong("lastReviewedAtEpochMs"),
            createdAtEpochMs = o.optLong("createdAtEpochMs", exportedAt),
            studyItemId = o.optString("studyItemId", ""),
            explanationEn = o.optString("explanationEn", ""),
            explanationBn = o.optString("explanationBn", ""),
            clueEn = o.optString("clueEn", ""),
            clueBn = o.optString("clueBn", ""),
          ),
        )
      }
    }

    val statuses = mutableListOf<WordStatusEntity>()
    root.optJSONArray("wordStatuses")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        statuses.add(
          WordStatusEntity(
            wordKey = o.getString("wordKey"),
            surface = o.optString("surface", o.getString("wordKey")),
            status = o.optString("status", "UNKNOWN"),
            updatedAtEpochMs = o.optLong("updatedAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val passageCompletions = mutableListOf<PassageCompletionEntity>()
    root.optJSONArray("passageCompletions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        passageCompletions.add(
          PassageCompletionEntity(
            passageId = o.getString("passageId"),
            completedAtEpochMs = o.optLong("completedAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val episodeCompletions = mutableListOf<EpisodeCompletionEntity>()
    root.optJSONArray("episodeCompletions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        episodeCompletions.add(
          EpisodeCompletionEntity(
            episodeId = o.getString("episodeId"),
            watchedAtEpochMs = o.optLong("watchedAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val activities = mutableListOf<DailyActivityEntity>()
    root.optJSONArray("dailyActivity")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        activities.add(
          DailyActivityEntity(
            dateIso = o.getString("dateIso"),
            reviewsCompleted = o.optInt("reviewsCompleted", 0),
            wordsMined = o.optInt("wordsMined", 0),
            immersionMinutes = o.optInt("immersionMinutes", 0),
          ),
        )
      }
    }

    val customPassages = mutableListOf<CustomPassageEntity>()
    root.optJSONArray("customPassages")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        customPassages.add(
          CustomPassageEntity(
            id = o.getString("id"),
            titleJp = o.getString("titleJp"),
            rawText = o.getString("rawText"),
            sourceSeries = o.optString("sourceSeries", "Custom Import"),
            sourceUrl = o.optString("sourceUrl", ""),
            createdAtEpochMs = o.optLong("createdAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val customEpisodes = mutableListOf<CustomEpisodeEntity>()
    root.optJSONArray("customEpisodes")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        customEpisodes.add(
          CustomEpisodeEntity(
            id = o.getString("id"),
            titleJp = o.getString("titleJp"),
            rawScript = o.getString("rawScript"),
            sourceSeries = o.optString("sourceSeries", "Custom Script"),
            sourceUrl = o.optString("sourceUrl", ""),
            createdAtEpochMs = o.optLong("createdAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val cachedTranslations = mutableListOf<CachedTranslationEntity>()
    root.optJSONArray("cachedTranslations")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        cachedTranslations.add(
          CachedTranslationEntity(
            cacheKey = o.getString("cacheKey"),
            itemType = o.optString("itemType", "WORD"),
            readingKana = o.optString("readingKana", ""),
            partOfSpeech = o.optString("partOfSpeech", ""),
            pitchAccent = o.optString("pitchAccent", ""),
            englishText = o.optString("englishText", ""),
            bengaliText = o.optString("bengaliText", ""),
            updatedAtEpochMs = o.optLong("updatedAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val studyProgress = mutableListOf<StudyProgressEntity>()
    root.optJSONArray("studyProgress")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        studyProgress.add(
          StudyProgressEntity(
            itemId = o.getString("itemId"),
            category = o.optString("category", "GRAMMAR"),
            jlptLevel = o.optString("jlptLevel", "N5"),
            completedCount = o.optInt("completedCount", 0),
            lastQuizCorrect = o.optBoolean("lastQuizCorrect", true),
            masteryLevel = o.optInt("masteryLevel", 1),
            updatedAtEpochMs = o.optLong("updatedAtEpochMs", exportedAt),
          ),
        )
      }
    }

    val generatedStudyItems = mutableListOf<GeneratedStudyItemEntity>()
    root.optJSONArray("generatedStudyItems")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        generatedStudyItems.add(
          GeneratedStudyItemEntity(
            id = o.getString("id"),
            category = o.optString("category", "GRAMMAR"),
            jlptLevel = o.optString("jlptLevel", "N5"),
            unitTitle = o.optString("unitTitle", "AI Study Unit"),
            payloadJson = o.getString("payloadJson"),
            createdAtEpochMs = o.optLong("createdAtEpochMs", exportedAt),
          ),
        )
      }
    }

    return ShioriBackupSnapshot(
      schemaVersion = version,
      exportedAtEpochMs = exportedAt,
      preferences = prefs,
      srsCards = cards,
      wordStatuses = statuses,
      passageCompletions = passageCompletions,
      episodeCompletions = episodeCompletions,
      dailyActivity = activities,
      customPassages = customPassages,
      customEpisodes = customEpisodes,
      cachedTranslations = cachedTranslations,
      studyProgress = studyProgress,
      generatedStudyItems = generatedStudyItems,
    )
  }
}
