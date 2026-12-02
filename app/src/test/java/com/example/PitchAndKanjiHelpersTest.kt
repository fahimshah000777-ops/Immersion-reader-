package com.example.data.nlp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchAndKanjiHelpersTest {

  @Test
  fun splitMorae_handlesYoonDigraphsAndKatakana() {
    assertEquals(listOf("きゅ", "う", "こ", "う"), PitchAndKanjiHelpers.splitMorae("きゅうこう"))
    assertEquals(listOf("きゅ", "う"), PitchAndKanjiHelpers.splitMorae("きゅう"))
    assertEquals(listOf("しゃ", "し", "ん"), PitchAndKanjiHelpers.splitMorae("シャシン"))
    assertTrue(PitchAndKanjiHelpers.splitMorae("   ").isEmpty())
  }

  @Test
  fun computePitchContour_supportsHeibanAtamadakaAndNakadaka() {
    val heiban = PitchAndKanjiHelpers.computePitchContour("しんごう", "[0]")
    assertNotNull(heiban)
    assertEquals(listOf(false, true, true, true), heiban!!.highs)
    assertEquals("Heiban (Flat)", heiban.patternName)

    val atamadaka = PitchAndKanjiHelpers.computePitchContour("あめ", "[1]")
    assertNotNull(atamadaka)
    assertEquals(listOf(true, false), atamadaka!!.highs)
    assertEquals("Atamadaka (Head-High)", atamadaka.patternName)

    val nakadaka = PitchAndKanjiHelpers.computePitchContour("こころ", "[2]")
    assertNotNull(nakadaka)
    assertEquals(listOf(false, true, false), nakadaka!!.highs)
    assertEquals("Nakadaka (Mid-Drop)", nakadaka.patternName)

    assertNull(PitchAndKanjiHelpers.computePitchContour("あめ", "no-pitch"))
  }

  @Test
  fun extractKanjiBreakdown_deduplicatesAndSkipsKana() {
    val breakdown = PitchAndKanjiHelpers.extractKanjiBreakdown("夜景を見ながら夜道を歩く")
    val chars = breakdown.map { it.kanji }
    assertEquals(listOf('夜', '景', '見', '道', '歩'), chars)
    assertEquals("night, evening", breakdown.first().meaning)
  }
}
