package com.example.data.nlp

data class KanjiInfo(
  val kanji: Char,
  val meaning: String,
  val readingHint: String,
)

data class PitchContour(
  val morae: List<String>,
  val highs: List<Boolean>,
  val patternName: String,
  val accentIndex: Int,
)

object PitchAndKanjiHelpers {

  private val smallYoonChars = setOf('ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ')

  fun splitMorae(kana: String): List<String> {
    if (kana.isBlank()) return emptyList()
    val hira = JapaneseTextProcessor.katakanaToHiragana(kana.trim())
    val morae = mutableListOf<String>()
    var i = 0
    while (i < hira.length) {
      val ch = hira[i]
      if (i + 1 < hira.length && hira[i + 1] in smallYoonChars) {
        morae.add(hira.substring(i, i + 2))
        i += 2
      } else {
        morae.add(ch.toString())
        i++
      }
    }
    return morae
  }

  fun computePitchContour(readingKana: String, pitchTag: String): PitchContour? {
    val morae = splitMorae(readingKana)
    if (morae.isEmpty()) return null
    val cleanNumber = pitchTag.filter { it.isDigit() }.toIntOrNull() ?: return null
    val n = morae.size
    val accent = cleanNumber.coerceIn(0, n)

    val highs = List(n) { idx ->
      val moraPos = idx + 1 // 1-based
      when (accent) {
        0 -> moraPos > 1 // Heiban: L H H H...
        1 -> moraPos == 1 // Atamadaka: H L L L...
        else -> moraPos in 2..accent // Nakadaka / Odaka: L H ... H L...
      }
    }

    val patternName = when {
      accent == 0 -> "Heiban (Flat)"
      accent == 1 -> "Atamadaka (Head-High)"
      accent == n -> "Odaka (Tail-High)"
      else -> "Nakadaka (Mid-Drop)"
    }

    return PitchContour(
      morae = morae,
      highs = highs,
      patternName = patternName,
      accentIndex = accent,
    )
  }

  fun extractKanjiBreakdown(text: String): List<KanjiInfo> {
    val seen = mutableSetOf<Char>()
    val result = mutableListOf<KanjiInfo>()
    for (ch in text) {
      val code = ch.code
      val isKanji = code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
      if (isKanji && seen.add(ch)) {
        result.add(
          kanjiCatalog[ch] ?: KanjiInfo(
            kanji = ch,
            meaning = "Kanji character",
            readingHint = "U+${code.toString(16).uppercase()}",
          ),
        )
      }
    }
    return result
  }

  private val kanjiCatalog: Map<Char, KanjiInfo> = listOf(
    KanjiInfo('夜', "night, evening", "や / よる"),
    KanjiInfo('中', "inside, middle", "ちゅう / なか"),
    KanjiInfo('十', "ten", "じゅう / とお"),
    KanjiInfo('二', "two", "に / ふた"),
    KanjiInfo('時', "time, hour", "じ / とき"),
    KanjiInfo('過', "pass, exceed", "か / す(ぎる)"),
    KanjiInfo('雨', "rain", "う / あめ"),
    KanjiInfo('静', "quiet, still", "せい / しず(か)"),
    KanjiInfo('降', "fall, descend", "こう / ふ(る)"),
    KanjiInfo('始', "begin, start", "し / はじ(める)"),
    KanjiInfo('傘', "umbrella", "さん / かさ"),
    KanjiInfo('差', "hold up, difference", "さ / さ(す)"),
    KanjiInfo('近', "near, close", "きん / ちか(い)"),
    KanjiInfo('歩', "walk, step", "ほ / ある(く)"),
    KanjiInfo('自', "self", "じ / みずか(ら)"),
    KanjiInfo('動', "move, motion", "どう / うご(く)"),
    KanjiInfo('開', "open", "かい / あ(く)"),
    KanjiInfo('温', "warm", "おん / あたた(かい)"),
    KanjiInfo('空', "sky, empty", "くう / そら"),
    KanjiInfo('気', "spirit, air, mood", "き / け"),
    KanjiInfo('出', "exit, go out", "しゅつ / で(る)"),
    KanjiInfo('汁', "soup, broth, juice", "じゅう / しる"),
    KanjiInfo('香', "fragrance, scent", "こう / かお(り)"),
    KanjiInfo('広', "wide, spread", "こう / ひろ(がる)"),
    KanjiInfo('棚', "shelf, rack", "たな"),
    KanjiInfo('前', "before, in front", "ぜん / まえ"),
    KanjiInfo('迷', "hesitate, lost", "めい / まよ(う)"),
    KanjiInfo('末', "end, tip", "まつ / すえ"),
    KanjiInfo('大', "big, large", "だい / おお(きい)"),
    KanjiInfo('根', "root, base", "こん / ね"),
    KanjiInfo('玉', "ball, jewel", "ぎょく / たま"),
    KanjiInfo('子', "child, small", "し / こ"),
    KanjiInfo('熱', "hot, fever, passion", "ねつ / あつ(い)"),
    KanjiInfo('珈', "coffee (ateji)", "か"),
    KanjiInfo('琲', "coffee (ateji)", "ひ"),
    KanjiInfo('選', "choose, select", "せん / えら(ぶ)"),
    KanjiInfo('路', "road, path", "ろ / みち"),
    KanjiInfo('地', "ground, earth", "ち / じ"),
    KanjiInfo('奥', "inner, deep", "おう / おく"),
    KanjiInfo('控', "refrain, modest", "こう / ひか(える)"),
    KanjiInfo('灯', "lamp, light", "とう / あかり"),
    KanjiInfo('木', "tree, wood", "もく / き"),
    KanjiInfo('造', "make, build", "ぞう / つく(る)"),
    KanjiInfo('喫', "consume, drink", "きつ"),
    KanjiInfo('茶', "tea", "ちゃ / さ"),
    KanjiInfo('店', "shop, store", "てん / みせ"),
    KanjiInfo('席', "seat, place", "せき"),
    KanjiInfo('座', "sit", "ざ / すわ(る)"),
    KanjiInfo('主', "master, owner", "しゅ / ぬし"),
    KanjiInfo('丁', "careful, section", "てい"),
    KanjiInfo('寧', "polite, peaceful", "ねい"),
    KanjiInfo('淹', "steep, brew", "えん / い(れる)"),
    KanjiInfo('窓', "window", "そう / まど"),
    KanjiInfo('外', "outside", "がい / そと"),
    KanjiInfo('石', "stone", "せき / いし"),
    KanjiInfo('畳', "tatami, fold", "じょう / たたみ"),
    KanjiInfo('粒', "grain, drop", "りゅう / つぶ"),
    KanjiInfo('弾', "repel, pluck", "だん / はじ(く)"),
    KanjiInfo('夕', "evening", "せき / ゆう"),
    KanjiInfo('暮', "dusk, live", "ぼ / く(れる)"),
    KanjiInfo('色', "color", "しょく / いろ"),
    KanjiInfo('染', "dye, tint", "せん / そ(まる)"),
    KanjiInfo('毎', "every", "まい"),
    KanjiInfo('朝', "morning", "ちょう / あさ"),
    KanjiInfo('七', "seven", "しち / なな"),
    KanjiInfo('半', "half", "はん"),
    KanjiInfo('家', "house, home", "か / いえ"),
    KanjiInfo('駅', "station", "えき"),
    KanjiInfo('急', "hurry, sudden", "きゅう / いそ(ぐ)"),
    KanjiInfo('電', "electricity", "でん"),
    KanjiInfo('車', "vehicle, wheel", "しゃ / くるま"),
    KanjiInfo('少', "few, little", "しょう / すこ(し)"),
    KanjiInfo('混', "mix, crowd", "こん / こ(む)"),
    KanjiInfo('単', "single, simple", "たん"),
    KanjiInfo('語', "word, language", "ご / かた(る)"),
    KanjiInfo('復', "return, repeat", "ふく"),
    KanjiInfo('習', "learn, study", "しゅう / なら(う)"),
    KanjiInfo('間', "interval, space", "かん / あいだ"),
    KanjiInfo('信', "trust, signal", "しん"),
    KanjiInfo('号', "number, signal", "ごう"),
    KanjiInfo('青', "blue, green", "せい / あお"),
    KanjiInfo('変', "change, strange", "へん / か(わる)"),
    KanjiInfo('一', "one", "いち / ひと"),
    KanjiInfo('斉', "together, equal", "せい"),
    KanjiInfo('濡', "get wet", "じゅ / ぬ(れる)"),
    KanjiInfo('看', "watch, sign", "かん"),
    KanjiInfo('板', "board, plank", "はん / いた"),
    KanjiInfo('映', "reflect, project", "えい / うつ(る)"),
    KanjiInfo('街', "street, town", "がい / まち"),
    KanjiInfo('全', "all, whole", "ぜん / まった(く)"),
    KanjiInfo('体', "body, form", "たい / からだ"),
    KanjiInfo('画', "picture, plan", "が / かく"),
    KanjiInfo('最', "most, utmost", "さい / もっと(も)"),
    KanjiInfo('後', "after, behind", "ご / あと"),
    KanjiInfo('展', "unfold, expand", "てん"),
    KanjiInfo('開', "open, unfold", "かい / ひら(く)"),
    KanjiInfo('驚', "surprise", "きょう / おどろ(く)"),
    KanjiInfo('前', "front, before", "ぜん / まえ"),
    KanjiInfo('伏', "hide, lay down", "ふく / ふ(せる)"),
    KanjiInfo('線', "line, track", "せん"),
    KanjiInfo('部', "part, section", "ぶ"),
    KanjiInfo('回', "turn, times", "かい / まわ(る)"),
    KanjiInfo('収', "collect, resolve", "しゅう / おさ(める)"),
    KanjiInfo('音', "sound", "おん / おと"),
    KanjiInfo('楽', "music, comfort", "がく / たの(しい)"),
    KanjiInfo('像', "image, figure", "ぞう"),
    KanjiInfo('高', "high, tall", "こう / たか(い)"),
    KanjiInfo('観', "view, watch", "かん / み(る)"),
    KanjiInfo('員', "member, staff", "いん"),
    KanjiInfo('召', "summon, eat (hon.)", "しょう / め(す)"),
    KanjiInfo('飲', "drink", "いん / の(む)"),
    KanjiInfo('浅', "shallow, light", "せん / あさ(い)"),
    KanjiInfo('煎', "roast, boil", "せん / い(る)"),
    KanjiInfo('願', "wish, request", "がん / ねが(う)"),
    KanjiInfo('本', "origin, book", "ほん / もと"),
    KanjiInfo('日', "day, sun", "にち / ひ"),
    KanjiInfo('豆', "bean", "とう / まめ"),
    KanjiInfo('産', "produce, origin", "さん / う(む)"),
    KanjiInfo('焼', "bake, grill", "しょう / や(く)"),
    KanjiInfo('立', "stand, fresh", "りつ / た(つ)"),
    KanjiInfo('山', "mountain", "さん / やま"),
    KanjiInfo('手', "hand", "しゅ / て"),
    KanjiInfo('内', "inside, inner", "ない / うち"),
    KanjiInfo('行', "go, conduct", "こう / い(く)"),
    KanjiInfo('階', "floor, stairs", "かい"),
    KanjiInfo('段', "step, grade", "だん"),
    KanjiInfo('上', "up, rise", "じょう / あ(がる)"),
    KanjiInfo('右', "right", "う / みぎ"),
    KanjiInfo('番', "number, turn", "ばん"),
    KanjiInfo('放', "release, after", "ほう / はな(つ)"),
    KanjiInfo('課', "lesson, section", "か"),
    KanjiInfo('屋', "roof, shop", "おく / や"),
    KanjiInfo('待', "wait", "たい / ま(つ)"),
    KanjiInfo('決', "decide", "けつ / き(める)"),
    KanjiInfo('君', "you (casual)", "くん / きみ"),
    KanjiInfo('俺', "I, me (casual male)", "おれ"),
    KanjiInfo('真', "true, genuine", "しん / ま"),
    KanjiInfo('付', "attach, accompany", "ふ / つ(く)"),
    KanjiInfo('合', "fit, meet", "ごう / あ(う)"),
    KanjiInfo('勉', "exertion, study", "べん"),
    KanjiInfo('強', "strong, study", "きょう / つよ(い)"),
    KanjiInfo('読', "read", "どく / よ(む)"),
    KanjiInfo('書', "write, book", "しょ / か(く)"),
    KanjiInfo('桜', "cherry blossom", "おう / さくら"),
    KanjiInfo('春', "spring", "しゅん / はる"),
    KanjiInfo('友', "friend", "ゆう / とも"),
    KanjiInfo('達', "plural, reach", "たつ"),
    KanjiInfo('話', "speak, story", "わ / はな(す)"),
    KanjiInfo('新', "new", "しん / あたら(しい)"),
    KanjiInfo('宿', "inn, lodge", "しゅく / やど"),
    KanjiInfo('京', "capital", "きょう"),
    KanjiInfo('都', "metropolis", "と / みやこ"),
  ).associateBy { it.kanji }
}
