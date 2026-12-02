package com.example

import com.example.data.local.SrsCardEntity
import com.example.data.local.SrsScheduler
import com.example.data.model.JlptLevel
import com.example.data.model.SrsGrade
import com.example.data.sample.JlptCurriculumData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JlptCurriculumTest {

  @Test
  fun `starter curriculum covers N5 through N1 with Cure Dolly logic Kanji clues and Bengali`() {
    JlptLevel.entries.forEach { level ->
      val gram = JlptCurriculumData.grammarLessons.filter { it.jlptLevel == level }
      val kanji = JlptCurriculumData.kanjiLessons.filter { it.jlptLevel == level }
      val vocab = JlptCurriculumData.vocabLessons.filter { it.jlptLevel == level }

      assertTrue("Missing grammar for ${level.code}", gram.isNotEmpty())
      assertTrue("Missing kanji for ${level.code}", kanji.isNotEmpty())
      assertTrue("Missing vocab for ${level.code}", vocab.isNotEmpty())

      gram.forEach { g ->
        assertTrue(g.cureDollyBreakdownEn.isNotBlank())
        assertTrue(g.cureDollyBreakdownBn.isNotBlank())
        assertTrue(g.examples.isNotEmpty())
        assertTrue(g.quizCorrectOption in g.quizOptions)
      }
      kanji.forEach { k ->
        assertTrue(k.memorableClueEn.isNotBlank())
        assertTrue(k.memorableClueBn.isNotBlank())
        assertTrue(k.detailedExplanationEn.isNotBlank())
        assertTrue(k.detailedExplanationBn.isNotBlank())
        assertTrue(k.compounds.isNotEmpty())
        assertTrue(k.quizCorrectOption in k.quizOptions)
      }
      vocab.forEach { v ->
        assertTrue(v.meaningEn.isNotBlank())
        assertTrue(v.meaningBn.isNotBlank())
        assertTrue(v.romaji.isNotBlank())
        assertTrue(v.quizCorrectOption in v.quizOptions)
      }
    }
  }

  @Test
  fun `JlptLevel fromCode resolves all levels case-insensitively`() {
    assertEquals(JlptLevel.N5, JlptLevel.fromCode("n5"))
    assertEquals(JlptLevel.N4, JlptLevel.fromCode("N4"))
    assertEquals(JlptLevel.N3, JlptLevel.fromCode("N3"))
    assertEquals(JlptLevel.N2, JlptLevel.fromCode("n2"))
    assertEquals(JlptLevel.N1, JlptLevel.fromCode("N1"))
    assertEquals(JlptLevel.N5, JlptLevel.fromCode("unknown"))
  }

  @Test
  fun `SrsScheduler schedules unified Grammar and Kanji study cards properly`() {
    val now = 1_700_000_000_000L
    val g = JlptCurriculumData.grammarLessons.first()
    val card = SrsCardEntity(
      id = "study_${g.id}",
      wordSurface = g.pattern,
      readingKana = g.readingKana,
      meaning = g.titleEn,
      meaningBn = g.titleBn,
      pitchAccent = "",
      jlptLevel = g.jlptLevel.code,
      partOfSpeech = "Grammar",
      exampleSentenceJp = g.examples.first().japanese,
      exampleSentenceEn = g.examples.first().english,
      exampleSentenceBn = g.examples.first().bengali,
      sourceContext = "Study Path • N5",
      cardType = "GRAMMAR",
      isStarter = false,
      easeFactor = 2.5,
      intervalDays = 0,
      repetitions = 0,
      dueAtEpochMs = now,
      lastReviewedAtEpochMs = null,
      createdAtEpochMs = now,
      studyItemId = g.id,
      explanationEn = g.cureDollyBreakdownEn,
      explanationBn = g.cureDollyBreakdownBn,
    )

    val firstGood = SrsScheduler.schedule(card, SrsGrade.GOOD, now)
    assertEquals(1, firstGood.nextIntervalDays)
    assertEquals(1, firstGood.nextRepetitions)

    val updated = card.copy(
      easeFactor = firstGood.nextEaseFactor,
      intervalDays = firstGood.nextIntervalDays,
      repetitions = firstGood.nextRepetitions,
    )
    val secondGood = SrsScheduler.schedule(updated, SrsGrade.GOOD, now)
    assertEquals(4, secondGood.nextIntervalDays)
    assertEquals(2, secondGood.nextRepetitions)
  }
}
