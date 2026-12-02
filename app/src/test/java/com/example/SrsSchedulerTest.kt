package com.example

import com.example.data.local.SrsCardEntity
import com.example.data.local.SrsScheduler
import com.example.data.model.SrsGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsSchedulerTest {

  private fun newCard() = SrsCardEntity(
    id = "c1",
    wordSurface = "香り",
    readingKana = "かおり",
    meaning = "aroma",
    pitchAccent = "[0]",
    jlptLevel = "N3",
    partOfSpeech = "Noun",
    exampleSentenceJp = "出汁の香りが広がる。",
    exampleSentenceEn = "The aroma of broth spreads.",
    isStarter = false,
    easeFactor = 2.5,
    intervalDays = 0,
    repetitions = 0,
    dueAtEpochMs = 1_000_000L,
    lastReviewedAtEpochMs = null,
    createdAtEpochMs = 900_000L,
  )

  @Test
  fun `SM2 scheduler computes distinct intervals for Again Hard Good Easy`() {
    val now = 2_000_000L
    val card = newCard()

    val again = SrsScheduler.schedule(card, SrsGrade.AGAIN, now)
    val hard = SrsScheduler.schedule(card, SrsGrade.HARD, now)
    val good = SrsScheduler.schedule(card, SrsGrade.GOOD, now)
    val easy = SrsScheduler.schedule(card, SrsGrade.EASY, now)

    assertEquals("10m", again.previewLabel)
    assertEquals(0, again.nextRepetitions)

    assertEquals("1d", hard.previewLabel)
    assertEquals(1, hard.nextRepetitions)

    assertEquals("1d", good.previewLabel)
    assertEquals(1, good.nextRepetitions)

    assertEquals("4d", easy.previewLabel)
    assertTrue(easy.nextDueAtEpochMs > good.nextDueAtEpochMs)
  }
}
