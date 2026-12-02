package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class JlptLevel(
  val code: String,
  val subtitleEn: String,
  val subtitleBn: String,
) {
  N5("N5", "Core Engine", "মূল ভিত্তি"),
  N4("N4", "Helper Chains", "বাক্য গঠন"),
  N3("N3", "Natural Logic", "দৈনন্দিন প্রবাহ"),
  N2("N2", "Media & Nuance", "মিডিয়া ও সূক্ষ্ম অর্থ"),
  N1("N1", "Mastery & Depth", "উচ্চতর দক্ষতা");

  companion object {
    fun fromCode(code: String): JlptLevel =
      entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: N5
  }
}

enum class StudyCategory(val label: String, val labelBn: String) {
  GRAMMAR("Grammar", "ব্যাকরণ"),
  KANJI("Kanji", "কাঞ্জি"),
  VOCABULARY("Vocabulary", "শব্দভাণ্ডার"),
}

data class StudyExampleSentence(
  val japanese: String,
  val readingKana: String,
  val english: String,
  val bengali: String,
  val breakdownNote: String = "",
)

data class GrammarLessonItem(
  val id: String,
  val jlptLevel: JlptLevel,
  val unitTitle: String,
  val pattern: String,
  val readingKana: String,
  val titleEn: String,
  val titleBn: String,
  val summaryEn: String,
  val summaryBn: String,
  val cureDollyBreakdownEn: String,
  val cureDollyBreakdownBn: String,
  val examples: List<StudyExampleSentence>,
  val quizPromptJp: String,
  val quizReadingKana: String,
  val quizPromptEn: String,
  val quizPromptBn: String,
  val quizOptions: List<String>,
  val quizCorrectOption: String,
  val quizExplanationEn: String,
  val quizExplanationBn: String,
  val isAiGenerated: Boolean = false,
)

data class KanjiLessonItem(
  val id: String,
  val jlptLevel: JlptLevel,
  val unitTitle: String,
  val kanji: String,
  val meaningEn: String,
  val meaningBn: String,
  val onyomi: String,
  val kunyomi: String,
  val radicalsAndComponents: String,
  val strokeCount: Int,
  val detailedExplanationEn: String,
  val detailedExplanationBn: String,
  val memorableClueEn: String,
  val memorableClueBn: String,
  val compounds: List<StudyExampleSentence>,
  val quizPromptJp: String,
  val quizOptions: List<String>,
  val quizCorrectOption: String,
  val isAiGenerated: Boolean = false,
)

data class VocabLessonItem(
  val id: String,
  val jlptLevel: JlptLevel,
  val unitTitle: String,
  val word: String,
  val readingKana: String,
  val romaji: String,
  val partOfSpeech: String,
  val pitchAccent: String,
  val meaningEn: String,
  val meaningBn: String,
  val example: StudyExampleSentence,
  val quizPromptJp: String,
  val quizOptions: List<String>,
  val quizCorrectOption: String,
  val isAiGenerated: Boolean = false,
)

object StudyItemJsonCodec {

  private fun encodeExample(ex: StudyExampleSentence): JSONObject =
    JSONObject().apply {
      put("japanese", ex.japanese)
      put("readingKana", ex.readingKana)
      put("english", ex.english)
      put("bengali", ex.bengali)
      put("breakdownNote", ex.breakdownNote)
    }

  private fun decodeExample(obj: JSONObject): StudyExampleSentence =
    StudyExampleSentence(
      japanese = obj.optString("japanese", ""),
      readingKana = obj.optString("readingKana", ""),
      english = obj.optString("english", ""),
      bengali = obj.optString("bengali", ""),
      breakdownNote = obj.optString("breakdownNote", ""),
    )

  fun encodeGrammar(item: GrammarLessonItem): String =
    JSONObject().apply {
      put("id", item.id)
      put("jlptLevel", item.jlptLevel.code)
      put("unitTitle", item.unitTitle)
      put("pattern", item.pattern)
      put("readingKana", item.readingKana)
      put("titleEn", item.titleEn)
      put("titleBn", item.titleBn)
      put("summaryEn", item.summaryEn)
      put("summaryBn", item.summaryBn)
      put("cureDollyBreakdownEn", item.cureDollyBreakdownEn)
      put("cureDollyBreakdownBn", item.cureDollyBreakdownBn)
      put("examples", JSONArray().apply { item.examples.forEach { put(encodeExample(it)) } })
      put("quizPromptJp", item.quizPromptJp)
      put("quizReadingKana", item.quizReadingKana)
      put("quizPromptEn", item.quizPromptEn)
      put("quizPromptBn", item.quizPromptBn)
      put("quizOptions", JSONArray(item.quizOptions))
      put("quizCorrectOption", item.quizCorrectOption)
      put("quizExplanationEn", item.quizExplanationEn)
      put("quizExplanationBn", item.quizExplanationBn)
      put("isAiGenerated", item.isAiGenerated)
    }.toString()

  fun decodeGrammar(raw: String): GrammarLessonItem? = runCatching {
    val o = JSONObject(raw)
    val examplesArr = o.optJSONArray("examples") ?: JSONArray()
    val examples = (0 until examplesArr.length()).map { decodeExample(examplesArr.getJSONObject(it)) }
    val optionsArr = o.optJSONArray("quizOptions") ?: JSONArray()
    val options = (0 until optionsArr.length()).map { optionsArr.getString(it) }
    GrammarLessonItem(
      id = o.getString("id"),
      jlptLevel = JlptLevel.fromCode(o.optString("jlptLevel", "N5")),
      unitTitle = o.optString("unitTitle", "AI Study Unit"),
      pattern = o.getString("pattern"),
      readingKana = o.optString("readingKana", ""),
      titleEn = o.optString("titleEn", ""),
      titleBn = o.optString("titleBn", ""),
      summaryEn = o.optString("summaryEn", ""),
      summaryBn = o.optString("summaryBn", ""),
      cureDollyBreakdownEn = o.optString("cureDollyBreakdownEn", ""),
      cureDollyBreakdownBn = o.optString("cureDollyBreakdownBn", ""),
      examples = examples,
      quizPromptJp = o.optString("quizPromptJp", ""),
      quizReadingKana = o.optString("quizReadingKana", ""),
      quizPromptEn = o.optString("quizPromptEn", ""),
      quizPromptBn = o.optString("quizPromptBn", ""),
      quizOptions = options,
      quizCorrectOption = o.optString("quizCorrectOption", options.firstOrNull().orEmpty()),
      quizExplanationEn = o.optString("quizExplanationEn", ""),
      quizExplanationBn = o.optString("quizExplanationBn", ""),
      isAiGenerated = o.optBoolean("isAiGenerated", true),
    )
  }.getOrNull()

  fun encodeKanji(item: KanjiLessonItem): String =
    JSONObject().apply {
      put("id", item.id)
      put("jlptLevel", item.jlptLevel.code)
      put("unitTitle", item.unitTitle)
      put("kanji", item.kanji)
      put("meaningEn", item.meaningEn)
      put("meaningBn", item.meaningBn)
      put("onyomi", item.onyomi)
      put("kunyomi", item.kunyomi)
      put("radicalsAndComponents", item.radicalsAndComponents)
      put("strokeCount", item.strokeCount)
      put("detailedExplanationEn", item.detailedExplanationEn)
      put("detailedExplanationBn", item.detailedExplanationBn)
      put("memorableClueEn", item.memorableClueEn)
      put("memorableClueBn", item.memorableClueBn)
      put("compounds", JSONArray().apply { item.compounds.forEach { put(encodeExample(it)) } })
      put("quizPromptJp", item.quizPromptJp)
      put("quizOptions", JSONArray(item.quizOptions))
      put("quizCorrectOption", item.quizCorrectOption)
      put("isAiGenerated", item.isAiGenerated)
    }.toString()

  fun decodeKanji(raw: String): KanjiLessonItem? = runCatching {
    val o = JSONObject(raw)
    val compArr = o.optJSONArray("compounds") ?: JSONArray()
    val compounds = (0 until compArr.length()).map { decodeExample(compArr.getJSONObject(it)) }
    val optionsArr = o.optJSONArray("quizOptions") ?: JSONArray()
    val options = (0 until optionsArr.length()).map { optionsArr.getString(it) }
    KanjiLessonItem(
      id = o.getString("id"),
      jlptLevel = JlptLevel.fromCode(o.optString("jlptLevel", "N5")),
      unitTitle = o.optString("unitTitle", "AI Kanji Unit"),
      kanji = o.getString("kanji"),
      meaningEn = o.optString("meaningEn", ""),
      meaningBn = o.optString("meaningBn", ""),
      onyomi = o.optString("onyomi", ""),
      kunyomi = o.optString("kunyomi", ""),
      radicalsAndComponents = o.optString("radicalsAndComponents", ""),
      strokeCount = o.optInt("strokeCount", 6),
      detailedExplanationEn = o.optString("detailedExplanationEn", ""),
      detailedExplanationBn = o.optString("detailedExplanationBn", ""),
      memorableClueEn = o.optString("memorableClueEn", ""),
      memorableClueBn = o.optString("memorableClueBn", ""),
      compounds = compounds,
      quizPromptJp = o.optString("quizPromptJp", ""),
      quizOptions = options,
      quizCorrectOption = o.optString("quizCorrectOption", options.firstOrNull().orEmpty()),
      isAiGenerated = o.optBoolean("isAiGenerated", true),
    )
  }.getOrNull()

  fun encodeVocab(item: VocabLessonItem): String =
    JSONObject().apply {
      put("id", item.id)
      put("jlptLevel", item.jlptLevel.code)
      put("unitTitle", item.unitTitle)
      put("word", item.word)
      put("readingKana", item.readingKana)
      put("romaji", item.romaji)
      put("partOfSpeech", item.partOfSpeech)
      put("pitchAccent", item.pitchAccent)
      put("meaningEn", item.meaningEn)
      put("meaningBn", item.meaningBn)
      put("example", encodeExample(item.example))
      put("quizPromptJp", item.quizPromptJp)
      put("quizOptions", JSONArray(item.quizOptions))
      put("quizCorrectOption", item.quizCorrectOption)
      put("isAiGenerated", item.isAiGenerated)
    }.toString()

  fun decodeVocab(raw: String): VocabLessonItem? = runCatching {
    val o = JSONObject(raw)
    val exObj = o.optJSONObject("example") ?: JSONObject()
    val optionsArr = o.optJSONArray("quizOptions") ?: JSONArray()
    val options = (0 until optionsArr.length()).map { optionsArr.getString(it) }
    VocabLessonItem(
      id = o.getString("id"),
      jlptLevel = JlptLevel.fromCode(o.optString("jlptLevel", "N5")),
      unitTitle = o.optString("unitTitle", "AI Vocabulary Unit"),
      word = o.getString("word"),
      readingKana = o.optString("readingKana", ""),
      romaji = o.optString("romaji", ""),
      partOfSpeech = o.optString("partOfSpeech", "Noun"),
      pitchAccent = o.optString("pitchAccent", "[0]"),
      meaningEn = o.optString("meaningEn", ""),
      meaningBn = o.optString("meaningBn", ""),
      example = decodeExample(exObj),
      quizPromptJp = o.optString("quizPromptJp", ""),
      quizOptions = options,
      quizCorrectOption = o.optString("quizCorrectOption", options.firstOrNull().orEmpty()),
      isAiGenerated = o.optBoolean("isAiGenerated", true),
    )
  }.getOrNull()
}
