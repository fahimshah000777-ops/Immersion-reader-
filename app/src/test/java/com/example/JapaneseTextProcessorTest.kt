package com.example

import com.example.data.model.ComprehensionCalculator
import com.example.data.model.WordStatus
import com.example.data.nlp.JapaneseTextProcessor
import com.example.data.sample.HikidasuNihongoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JapaneseTextProcessorTest {

  @Test
  fun `kanaToRomaji converts hiragana and katakana accurately`() {
    assertEquals("konbini", JapaneseTextProcessor.kanaToRomaji("こんびに"))
    assertEquals("ki", JapaneseTextProcessor.kanaToRomaji("き"))
    assertEquals("kissaten", JapaneseTextProcessor.kanaToRomaji("きっさてん"))
    assertEquals("koohii", JapaneseTextProcessor.kanaToRomaji("コーヒー"))
    assertEquals("nihongo", JapaneseTextProcessor.kanaToRomaji("にほんご"))
  }

  @Test
  fun `tokenizeSentence segments Japanese text into clickable tokens with Bengali meanings`() {
    val tokens = JapaneseTextProcessor.tokenizeSentence("毎朝コーヒーを飲みます。")
    val surfaces = tokens.map { it.surface }
    assertTrue("毎朝" in surfaces)
    assertTrue("コーヒー" in surfaces)
    assertTrue("飲みます" in surfaces)
    val coffee = tokens.first { it.surface == "コーヒー" }
    assertEquals("Noun", coffee.partOfSpeech)
    assertTrue(coffee.meaningBn.isNotBlank())
  }

  @Test
  fun `buildCustomPassage splits sentences and preserves source metadata`() {
    val passage = JapaneseTextProcessor.buildCustomPassage(
      rawTitle = "テスト",
      rawText = "今日は良い天気です。京都へ行きます。",
      sourceSeries = "Hikidasu Nihongo",
      sourceUrl = HikidasuNihongoData.OFFICIAL_PORTAL_URL,
    )
    assertEquals("Custom", passage.category)
    assertEquals("Hikidasu Nihongo", passage.sourceSeries)
    assertEquals(HikidasuNihongoData.OFFICIAL_PORTAL_URL, passage.sourceUrl)
    assertEquals(2, passage.sentences.size)
  }

  @Test
  fun `buildCustomEpisode parses Speaker prefixes and preserves link`() {
    val episode = JapaneseTextProcessor.buildCustomEpisode(
      rawTitle = "スアン練習",
      rawScript = "スアン: はじめまして！\n先輩: ようこそ！",
      sourceSeries = "Hikidasu Nihongo",
      sourceUrl = HikidasuNihongoData.OFFICIAL_PORTAL_URL,
    )
    assertTrue(episode.isCustom)
    assertEquals(2, episode.lines.size)
    assertEquals("スアン", episode.lines[0].speakerJp)
    assertEquals("はじめまして！", episode.lines[0].japanese)
    assertEquals("先輩", episode.lines[1].speakerJp)
    assertEquals(HikidasuNihongoData.OFFICIAL_PORTAL_URL, episode.sourceUrl)
  }

  @Test
  fun `Hikidasu Nihongo segments and lines contain both English and Bengali text`() {
    assertEquals(3, HikidasuNihongoData.segmentPresets.size)
    HikidasuNihongoData.episodes.forEach { episode ->
      assertEquals(HikidasuNihongoData.OFFICIAL_PORTAL_URL, episode.sourceUrl)
      episode.lines.forEach { line ->
        assertTrue(line.english.isNotBlank())
        assertTrue(line.bengali.isNotBlank())
      }
    }
  }

  @Test
  fun `ComprehensionCalculator calculates known percentage excluding particles`() {
    val tokens = JapaneseTextProcessor.tokenizeSentence("毎朝コーヒーを飲みます。")
    val metrics = ComprehensionCalculator.fromTokens(
      tokens = tokens.asSequence(),
      wordStatusMap = mapOf(
        "毎朝" to WordStatus.KNOWN,
        "コーヒー" to WordStatus.LEARNING,
      ),
    )
    assertEquals(3, metrics.totalUniqueWords)
    assertEquals(1, metrics.knownCount)
    assertEquals(1, metrics.learningCount)
    assertEquals(1, metrics.newCount)
    assertEquals(33, metrics.knownPercent)
  }

  @Test
  fun `parseSubtitleOrScriptLines strips SRT and VTT metadata ruby tags and splits cleanly`() {
    val rawVtt = """
      WEBVTT
      Kind: captions
      Language: ja

      1
      00:00:05,000 --> 00:00:08,500
      <ruby>スアン<rt>すあん</rt></ruby>: <i>おはようございます！</i> 今日も頑張りましょう。

      2
      00:00:09,000 --> 00:00:12,000
      [00:09] 【先輩】よろしくお願いします。
    """.trimIndent()

    val lines = JapaneseTextProcessor.parseSubtitleOrScriptLines(rawVtt)
    assertEquals(3, lines.size)
    assertEquals("スアン", lines[0].speaker)
    assertEquals("00:05", lines[0].timestampLabel)
    assertEquals("おはようございます！", lines[0].text)

    assertEquals("スアン", lines[1].speaker)
    assertEquals(null, lines[1].timestampLabel)
    assertEquals("今日も頑張りましょう。", lines[1].text)

    assertEquals("先輩", lines[2].speaker)
    assertEquals("00:09", lines[2].timestampLabel)
    assertEquals("よろしくお願いします。", lines[2].text)
  }

  @Test
  fun `cleanSubtitleOrTranscriptText removes timecodes and builds clean custom passage`() {
    val rawSrt = """
      1
      00:01:12,100 --> 00:01:15,400
      <ruby>日本<rt>にほん</rt></ruby>のコンビニはとても便利です。

      2
      00:01:16,000 --> 00:01:19,000
      夜遅くまで開いています。
    """.trimIndent()

    val passage = JapaneseTextProcessor.buildCustomPassage(
      rawTitle = "Hikidasu VTT",
      rawText = rawSrt,
      sourceSeries = "Hikidasu Nihongo",
      sourceUrl = HikidasuNihongoData.OFFICIAL_PORTAL_URL,
    )
    assertEquals(2, passage.sentences.size)
    assertEquals("日本のコンビニはとても便利です。", passage.sentences[0].japanese)
    assertEquals("夜遅くまで開いています。", passage.sentences[1].japanese)
  }
}
