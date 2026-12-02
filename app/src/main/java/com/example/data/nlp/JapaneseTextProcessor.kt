package com.example.data.nlp

import com.example.data.model.DialogueEpisode
import com.example.data.model.DialogueLine
import com.example.data.model.ImmersionPassage
import com.example.data.model.ImmersionSentence
import com.example.data.model.JapaneseToken
import com.example.data.sample.BengaliTranslations
import com.example.data.sample.HikidasuNihongoData
import java.util.UUID

object JapaneseTextProcessor {

  private data class LexiconEntry(
    val surface: String,
    val reading: String,
    val baseForm: String,
    val meaning: String,
    val meaningBn: String,
    val pos: String,
    val pitch: String = "[0]",
    val jlpt: String = "N4",
  )

  private fun entry(
    surface: String,
    reading: String,
    baseForm: String,
    meaning: String,
    pos: String,
    pitch: String = "[0]",
    jlpt: String = "N4",
    meaningBn: String = "",
  ) = LexiconEntry(
    surface = surface,
    reading = reading,
    baseForm = baseForm,
    meaning = meaning,
    meaningBn = meaningBn.ifBlank { BengaliTranslations.wordToBn[baseForm].orEmpty() },
    pos = pos,
    pitch = pitch,
    jlpt = jlpt,
  )

  private val lexicon: List<LexiconEntry> = listOf(
    // Hikidasu Nihongo & onomatopoeia vocabulary
    entry("はじめまして", "はじめまして", "はじめまして", "nice to meet you", "Phrase", "[4]", "N5", "পরিচিত হয়ে ভালো লাগলো"),
    entry("よろしくお願いします", "よろしくおねがいします", "よろしくお願いします", "please treat me kindly", "Phrase", "[0]", "N5", "অনুগ্রহ করে সহযোগিতা করবেন"),
    entry("わくわく", "わくわく", "わくわく", "excited, thrilled with anticipation", "Onomatopoeia", "[1]", "N4", "আনন্দে রোমাঞ্চিত"),
    entry("どきどき", "どきどき", "どきどき", "heart pounding (nervous or excited)", "Onomatopoeia", "[1]", "N4", "বুক ধড়ফড় করা"),
    entry("ほっとしました", "ほっとしました", "ほっとする", "felt relieved", "Onomatopoeia", "[3]", "N3", "স্বস্তি পেলাম"),
    entry("ほっとした", "ほっとした", "ほっとする", "felt relieved", "Onomatopoeia", "[3]", "N3", "স্বস্তি পেল"),
    entry("ほっとする", "ほっとする", "ほっとする", "to feel relieved", "Onomatopoeia", "[3]", "N3", "স্বস্তি পাওয়া"),
    entry("にこにこ", "にこにこ", "にこにこ", "smiling warmly", "Onomatopoeia", "[1]", "N4", "মিষ্টি করে হাসা"),
    entry("びっくり", "びっくり", "びっくり", "surprised, startled", "Onomatopoeia", "[3]", "N5", "বিস্মিত হওয়া"),
    entry("ぴったり", "ぴったり", "ぴったり", "exact fit, spot on", "Onomatopoeia", "[3]", "N4", "একদম মানানসই"),
    entry("頑張ります", "がんばります", "頑張る", "will do my best", "Verb", "[4]", "N5", "চেষ্টা করবো"),
    entry("頑張る", "がんばる", "頑張る", "to do one's best, persevere", "Verb", "[3]", "N5", "সর্বোচ্চ চেষ্টা করা"),
    entry("生活", "せいかつ", "生活", "daily life, living", "Noun", "[0]", "N4", "দৈনন্দিন জীবন"),
    entry("文化体験", "ぶんかたいけん", "文化体験", "cultural experience", "Noun", "[4]", "N3", "সাংস্কৃতিক অভিজ্ঞতা"),
    entry("文化", "ぶんか", "文化", "culture", "Noun", "[1]", "N4", "সংস্কৃতি"),
    entry("体験", "たいけん", "体験", "personal experience", "Noun", "[0]", "N3", "অভিজ্ঞতা"),
    entry("伝統的", "でんとうてき", "伝統的", "traditional", "Na-Adj", "[0]", "N3", "ঐতিহ্যবাহী"),
    entry("伝統", "でんとう", "伝統", "tradition", "Noun", "[0]", "N3", "ঐতিহ্য"),
    entry("祭り", "まつり", "祭り", "festival", "Noun", "[0]", "N4", "উৎসব"),
    entry("感動します", "かんどうします", "感動する", "to be deeply moved", "Verb", "[5]", "N3", "আবেগাপ্লুত হওয়া"),
    entry("感動", "かんどう", "感動", "deep emotion, being moved", "Noun", "[0]", "N3", "গভীর আবেগ"),
    entry("応援", "おうえん", "応援", "cheering, support", "Noun", "[0]", "N4", "সমর্থন / উৎসাহ"),
    entry("挑戦", "ちょうせん", "挑戦", "challenge, attempt", "Noun", "[0]", "N3", "চ্যালেঞ্জ / প্রচেষ্টা"),
    entry("仲間", "なかま", "仲間", "companion, teammate", "Noun", "[3]", "N3", "সহকর্মী / বন্ধু"),
    entry("同僚", "どうりょう", "同僚", "coworker, colleague", "Noun", "[0]", "N3", "সহকর্মী"),
    entry("先輩", "せんぱい", "先輩", "senior coworker / upperclassman", "Noun", "[0]", "N4", "সিনিয়র সহকর্মী"),
    entry("笑顔", "えがお", "笑顔", "smiling face", "Noun", "[1]", "N4", "হাসিমুখ"),
    entry("ようこそ", "ようこそ", "ようこそ", "welcome!", "Phrase", "[1]", "N4", "স্বাগতম!"),
    entry("少しずつ", "すこしずつ", "少し", "little by little", "Adverb", "[4]", "N4", "একটু একটু করে"),
    entry("いつでも", "いつでも", "いつでも", "anytime, whenever", "Adverb", "[1]", "N4", "যেকোনো সময়"),
    entry("これから", "これから", "これから", "from now on", "Adverb", "[0]", "N5", "এখন থেকে"),

    // Common expressions & greetings
    entry("おはようございます", "おはようございます", "おはようございます", "good morning (polite)", "Phrase", "[6]", "N5", "শুভ সকাল (ভদ্র)"),
    entry("ありがとうございます", "ありがとうございます", "ありがとうございます", "thank you very much", "Phrase", "[2]", "N5", "অনেক ধন্যবাদ"),
    entry("いただきます", "いただきます", "いただきます", "thank you for the meal (before eating)", "Phrase", "[5]", "N5", "খাবারের আগে কৃতজ্ঞতা"),
    entry("ごちそうさまでした", "ごちそうさまでした", "ごちそうさまでした", "thank you for the meal (after eating)", "Phrase", "[6]", "N5", "খাবারের পর কৃতজ্ঞতা"),
    entry("いらっしゃいませ", "いらっしゃいませ", "いらっしゃいませ", "welcome (to a shop/restaurant)", "Phrase", "[6]", "N5", "স্বাগতম (দোকানে)"),
    entry("すみません", "すみません", "すみません", "excuse me, I'm sorry", "Phrase", "[4]", "N5", "মাফ করবেন / দুঃখিত"),
    entry("こんにちは", "こんにちは", "こんにちは", "hello, good afternoon", "Phrase", "[5]", "N5", "হ্যালো / নমস্কার"),
    entry("こんばんは", "こんばんは", "こんばんは", "good evening", "Phrase", "[5]", "N5", "শুভ সন্ধ্যা"),
    entry("お願いします", "おねがいします", "お願いする", "please (request)", "Phrase", "[0]", "N5", "অনুগ্রহ করে"),
    entry("大丈夫", "だいじょうぶ", "大丈夫", "alright, okay, no problem", "Na-Adj", "[3]", "N5", "ঠিক আছে / সমস্যা নেই"),
    entry("本当", "ほんとう", "本当", "truth, reality, really", "Noun", "[0]", "N5", "সত্য / বাস্তব"),
    entry("本当に", "ほんとうに", "本当", "really, truly", "Adverb", "[0]", "N5", "সত্যিই"),

    // Core nouns & immersion vocabulary
    entry("日本語", "にほんご", "日本語", "Japanese language", "Noun", "[0]", "N5", "জাপানি ভাষা"),
    entry("日本", "にほん", "日本", "Japan", "Noun", "[2]", "N5", "জাপান"),
    entry("東京", "とうきょう", "東京", "Tokyo", "Noun", "[0]", "N5", "টোকিও"),
    entry("京都", "きょうと", "京都", "Kyoto", "Noun", "[1]", "N5", "কিয়োটো"),
    entry("渋谷", "しぶや", "渋谷", "Shibuya (Tokyo district)", "Noun", "[0]", "N4", "শিবুয়া (টোকিও)"),
    entry("新宿", "しんじゅく", "新宿", "Shinjuku (Tokyo district)", "Noun", "[0]", "N4", "শিনজুকু (টোকিও)"),
    entry("勉強", "べんきょう", "勉強", "study, studying", "Noun", "[0]", "N5", "পড়াশোনা"),
    entry("練習", "れんしゅう", "練習", "practice, training", "Noun", "[0]", "N4", "অনুশীলন"),
    entry("読書", "どくしょ", "読書", "reading books", "Noun", "[1]", "N3", "বই পড়া"),
    entry("会話", "かいわ", "会話", "conversation", "Noun", "[0]", "N4", "কথোপকথন"),
    entry("単語", "たんご", "単語", "vocabulary word", "Noun", "[0]", "N4", "শব্দ / ভোকাবুলারি"),
    entry("文法", "ぶんぽう", "文法", "grammar", "Noun", "[0]", "N4", "ব্যাকরণ"),
    entry("意味", "いみ", "意味", "meaning, significance", "Noun", "[1]", "N4", "অর্থ / মানে"),
    entry("発音", "はつおん", "発音", "pronunciation", "Noun", "[0]", "N4", "উচ্চারণ"),
    entry("漢字", "かんじ", "漢字", "kanji characters", "Noun", "[0]", "N5", "কাঞ্জি অক্ষর"),
    entry("学校", "がっこう", "学校", "school", "Noun", "[0]", "N5", "বিদ্যালয় / স্কুল"),
    entry("先生", "せんせい", "先生", "teacher, instructor", "Noun", "[3]", "N5", "শিক্ষক"),
    entry("学生", "がくせい", "学生", "student", "Noun", "[0]", "N5", "ছাত্র / ছাত্রী"),
    entry("友達", "ともだち", "友達", "friend", "Noun", "[0]", "N5", "বন্ধু"),
    entry("家族", "かぞく", "家族", "family", "Noun", "[1]", "N5", "পরিবার"),
    entry("時間", "じかん", "時間", "time, hour", "Noun", "[0]", "N5", "সময় / ঘণ্টা"),
    entry("今日", "きょう", "今日", "today", "Noun", "[1]", "N5", "আজ"),
    entry("昨日", "きのう", "昨日", "yesterday", "Noun", "[2]", "N5", "গতকাল"),
    entry("明日", "あした", "明日", "tomorrow", "Noun", "[3]", "N5", "আগামীকাল"),
    entry("毎日", "まいにち", "毎日", "every day", "Noun", "[1]", "N5", "প্রতিদিন"),
    entry("朝", "あさ", "朝", "morning", "Noun", "[1]", "N5", "সকাল"),
    entry("夜", "よる", "夜", "night, evening", "Noun", "[1]", "N5", "রাত"),
    entry("夜中", "よなか", "夜中", "middle of the night, midnight", "Noun", "[3]", "N4", "মাঝরাত"),
    entry("天気", "てんき", "天気", "weather", "Noun", "[1]", "N5", "আবহাওয়া"),
    entry("雨", "あめ", "雨", "rain", "Noun", "[1]", "N5", "বৃষ্টি"),
    entry("雪", "ゆき", "雪", "snow", "Noun", "[2]", "N5", "তুষার"),
    entry("風", "かぜ", "風", "wind, breeze", "Noun", "[0]", "N5", "বাতাস / হাওয়া"),
    entry("空", "そら", "空", "sky", "Noun", "[1]", "N5", "আকাশ"),
    entry("桜", "さくら", "桜", "cherry blossom", "Noun", "[0]", "N4", "সাকুরা ফুল"),
    entry("花", "はな", "花", "flower", "Noun", "[2]", "N5", "ফুল"),
    entry("山", "やま", "山", "mountain", "Noun", "[2]", "N5", "পাহাড় / পর্বত"),
    entry("川", "かわ", "川", "river", "Noun", "[2]", "N5", "নদী"),
    entry("海", "うみ", "海", "sea, ocean", "Noun", "[1]", "N5", "সমুদ্র"),
    entry("街", "まち", "街", "town, city streets", "Noun", "[2]", "N4", "শহর / রাস্তা"),
    entry("店", "みせ", "店", "shop, store", "Noun", "[2]", "N5", "দোকান"),
    entry("喫茶店", "きっさてん", "喫茶店", "traditional coffee house", "Noun", "[0]", "N5", "কিসসাতেন কফি হাউস"),
    entry("コンビニ", "こんびに", "コンビニ", "convenience store", "Noun", "[0]", "N5", "কনভিনিয়েন্স স্টোর"),
    entry("カフェ", "かふぇ", "カフェ", "café", "Noun", "[1]", "N5", "ক্যাফে"),
    entry("駅", "えき", "駅", "train station", "Noun", "[1]", "N5", "ট্রেন স্টেশন"),
    entry("電車", "でんしゃ", "電車", "train", "Noun", "[0]", "N5", "ট্রেন"),
    entry("自転車", "じてんしゃ", "自転車", "bicycle", "Noun", "[0]", "N5", "সাইকেল"),
    entry("家", "いえ", "家", "house, home", "Noun", "[2]", "N5", "বাড়ি / ঘর"),
    entry("部屋", "へや", "部屋", "room", "Noun", "[2]", "N5", "কক্ষ / রুম"),
    entry("窓", "まど", "窓", "window", "Noun", "[1]", "N5", "জানালা"),
    entry("本", "ほん", "本", "book", "Noun", "[1]", "N5", "বই"),
    entry("音楽", "おんがく", "音楽", "music", "Noun", "[1]", "N5", "সংগীত"),
    entry("映画", "えいが", "映画", "movie, film", "Noun", "[1]", "N5", "সিনেমা"),
    entry("写真", "しゃしん", "写真", "photograph, photo", "Noun", "[0]", "N5", "ছবি / ফটো"),
    entry("料理", "りょうり", "料理", "cooking, cuisine", "Noun", "[1]", "N5", "রান্না / খাবার"),
    entry("ご飯", "ごはん", "ご飯", "cooked rice, meal", "Noun", "[1]", "N5", "ভাত / খাবার"),
    entry("朝ご飯", "あさごはん", "朝ご飯", "breakfast", "Noun", "[3]", "N5", "সকালের নাস্তা"),
    entry("お茶", "おちゃ", "お茶", "tea, green tea", "Noun", "[0]", "N5", "চা"),
    entry("珈琲", "こーひー", "珈琲", "coffee", "Noun", "[3]", "N5", "কফি"),
    entry("コーヒー", "こーひー", "コーヒー", "coffee", "Noun", "[3]", "N5", "কফি"),
    entry("水", "みず", "水", "water", "Noun", "[0]", "N5", "পানি / জল"),
    entry("パン", "ぱん", "パン", "bread", "Noun", "[1]", "N5", "পাউরুটি"),
    entry("仕事", "しごと", "仕事", "work, job", "Noun", "[0]", "N5", "কাজ / চাকরি"),
    entry("会社", "かいしゃ", "会社", "company, office", "Noun", "[0]", "N5", "কোম্পানি / অফিস"),
    entry("電話", "でんわ", "電話", "telephone, phone call", "Noun", "[0]", "N5", "টেলিফোন / ফোন কল"),
    entry("携帯", "けいたい", "携帯", "mobile phone", "Noun", "[0]", "N4", "মোবাইল ফোন"),
    entry("傘", "かさ", "傘", "umbrella", "Noun", "[1]", "N5", "ছাতা"),
    entry("香り", "かおり", "香り", "aroma, fragrance", "Noun", "[0]", "N3", "সুবাস / সুগন্ধ"),
    entry("空気", "くうき", "空気", "air, atmosphere", "Noun", "[1]", "N4", "বাতাস / পরিবেশ"),
    entry("気持ち", "きもち", "気持ち", "feeling, mood", "Noun", "[0]", "N4", "অনুভূতি / মন"),
    entry("記憶", "きおく", "記憶", "memory, recollection", "Noun", "[0]", "N3", "স্মৃতি"),
    entry("経験", "けいけん", "経験", "experience", "Noun", "[0]", "N4", "অভিজ্ঞতা"),
    entry("場所", "ばしょ", "場所", "place, location", "Noun", "[0]", "N4", "স্থান / জায়গা"),
    entry("季節", "きせつ", "季節", "season", "Noun", "[1]", "N4", "ঋতু"),
    entry("春", "はる", "春", "spring", "Noun", "[1]", "N5", "বসন্তকাল"),
    entry("夏", "なつ", "夏", "summer", "Noun", "[2]", "N5", "গ্রীষ্মকাল"),
    entry("秋", "あき", "秋", "autumn, fall", "Noun", "[1]", "N5", "শরৎকাল"),
    entry("冬", "ふゆ", "冬", "winter", "Noun", "[2]", "N5", "শীতকাল"),
    entry("私", "わたし", "私", "I, me", "Pronoun", "[0]", "N5", "আমি"),
    entry("僕", "ぼく", "僕", "I, me (casual male)", "Pronoun", "[1]", "N4", "আমি (ছেলেদের অনানুষ্ঠানিক)"),
    entry("彼", "かれ", "彼", "he, him, boyfriend", "Pronoun", "[1]", "N4", "সে / প্রেমিক"),
    entry("彼女", "かのじょ", "彼女", "she, her, girlfriend", "Pronoun", "[1]", "N4", "সে / প্রেমিকা"),
    entry("人", "ひと", "人", "person, people", "Noun", "[0]", "N5", "মানুষ / ব্যক্তি"),

    // Verbs (dictionary & common inflected forms)
    entry("勉強します", "べんきょうします", "勉強する", "to study (polite)", "Verb", "[0]", "N5", "পড়াশোনা করা (ভদ্র)"),
    entry("勉強する", "べんきょうする", "勉強する", "to study", "Verb", "[0]", "N5", "পড়াশোনা করা"),
    entry("勉強して", "べんきょうして", "勉強する", "studying (te-form)", "Verb", "[0]", "N5", "পড়াশোনা করে"),
    entry("食べます", "たべます", "食べる", "to eat (polite)", "Verb", "[3]", "N5", "খাওয়া (ভদ্র)"),
    entry("食べた", "たべた", "食べる", "ate", "Verb", "[1]", "N5", "খেয়েছে"),
    entry("食べて", "たべて", "食べる", "eating (te-form)", "Verb", "[1]", "N5", "খেয়ে"),
    entry("食べる", "たべる", "食べる", "to eat", "Verb", "[2]", "N5", "খাওয়া"),
    entry("飲みます", "のみます", "飲む", "to drink (polite)", "Verb", "[3]", "N5", "পান করা (ভদ্র)"),
    entry("飲んだ", "のんだ", "飲む", "drank", "Verb", "[1]", "N5", "পান করেছে"),
    entry("飲んで", "のんで", "飲む", "drinking (te-form)", "Verb", "[1]", "N5", "পান করে"),
    entry("飲む", "のむ", "飲む", "to drink", "Verb", "[1]", "N5", "পান করা"),
    entry("行きます", "いきます", "行く", "to go (polite)", "Verb", "[3]", "N5", "যাওয়া (ভদ্র)"),
    entry("行った", "いった", "行く", "went", "Verb", "[0]", "N5", "গিয়েছে"),
    entry("行って", "いって", "行く", "going (te-form)", "Verb", "[0]", "N5", "গিয়ে"),
    entry("行く", "いく", "行く", "to go", "Verb", "[0]", "N5", "যাওয়া"),
    entry("来ます", "きます", "来る", "to come (polite)", "Verb", "[2]", "N5", "আসা (ভদ্র)"),
    entry("来た", "きた", "来る", "came", "Verb", "[1]", "N5", "এসেছে"),
    entry("来る", "くる", "来る", "to come", "Verb", "[1]", "N5", "আসা"),
    entry("見ます", "みます", "見る", "to see, watch (polite)", "Verb", "[2]", "N5", "দেখা (ভদ্র)"),
    entry("見た", "みた", "見る", "saw, watched", "Verb", "[1]", "N5", "দেখেছে"),
    entry("見る", "みる", "見る", "to see, watch", "Verb", "[1]", "N5", "দেখা"),
    entry("聞きます", "ききます", "聞く", "to listen, ask (polite)", "Verb", "[3]", "N5", "শোনা / জিজ্ঞাসা করা"),
    entry("聞いた", "きいた", "聞く", "heard, listened, asked", "Verb", "[0]", "N5", "শুনেছে / জিজ্ঞাসা করেছে"),
    entry("聞く", "きく", "聞く", "to listen, hear, ask", "Verb", "[0]", "N5", "শোনা / জিজ্ঞাসা করা"),
    entry("読みます", "よみます", "読む", "to read (polite)", "Verb", "[3]", "N5", "পড়া (ভদ্র)"),
    entry("読んだ", "よんだ", "読む", "read (past)", "Verb", "[1]", "N5", "পড়েছে"),
    entry("読んで", "よんで", "読む", "reading (te-form)", "Verb", "[1]", "N5", "পড়ে"),
    entry("読む", "よむ", "読む", "to read", "Verb", "[1]", "N5", "পড়া"),
    entry("書きます", "かきます", "書く", "to write (polite)", "Verb", "[3]", "N5", "লেখা (ভদ্র)"),
    entry("書いた", "かいた", "書く", "wrote", "Verb", "[1]", "N5", "লিখেছে"),
    entry("書く", "かく", "書く", "to write", "Verb", "[1]", "N5", "লেখা"),
    entry("話します", "はなします", "話す", "to speak, talk (polite)", "Verb", "[4]", "N5", "কথা বলা (ভদ্র)"),
    entry("話した", "はなした", "話す", "spoke, talked", "Verb", "[2]", "N5", "কথা বলেছে"),
    entry("話す", "はなす", "話す", "to speak, talk", "Verb", "[2]", "N5", "কথা বলা"),
    entry("歩きます", "あるきます", "歩く", "to walk (polite)", "Verb", "[4]", "N5", "হাঁটা (ভদ্র)"),
    entry("歩いて", "あるいて", "歩く", "walking (te-form)", "Verb", "[2]", "N5", "হেঁটে"),
    entry("歩く", "あるく", "歩く", "to walk", "Verb", "[2]", "N5", "হাঁটা"),
    entry("買います", "かいます", "買う", "to buy (polite)", "Verb", "[3]", "N5", "কেনা (ভদ্র)"),
    entry("買った", "かった", "買う", "bought", "Verb", "[0]", "N5", "কিনেছে"),
    entry("買う", "かう", "買う", "to buy", "Verb", "[0]", "N5", "কেনা"),
    entry("作ります", "つくります", "作る", "to make, cook (polite)", "Verb", "[4]", "N5", "তৈরি করা (ভদ্র)"),
    entry("作った", "つくった", "作る", "made, created", "Verb", "[2]", "N5", "তৈরি করেছে"),
    entry("作る", "つくる", "作る", "to make, create", "Verb", "[2]", "N5", "তৈরি করা"),
    entry("思います", "おもいます", "思う", "to think (polite)", "Verb", "[4]", "N4", "মনে করা / ভাবা"),
    entry("思った", "おもった", "思う", "thought", "Verb", "[2]", "N4", "ভেবেছে"),
    entry("思う", "おもう", "思う", "to think, feel", "Verb", "[2]", "N4", "ভাবা / অনুভব করা"),
    entry("分かります", "わかります", "分かる", "to understand (polite)", "Verb", "[4]", "N5", "বোঝা (ভদ্র)"),
    entry("分かる", "わかる", "分かる", "to understand", "Verb", "[2]", "N5", "বোঝা"),
    entry("知っています", "しっています", "知る", "to know (state)", "Verb", "[4]", "N5", "জানা"),
    entry("知る", "しる", "知る", "to know, learn", "Verb", "[0]", "N5", "জানা / চেনা"),
    entry("好き", "すき", "好き", "like, fond of", "Na-Adj", "[2]", "N5", "পছন্দ"),
    entry("大好き", "だいすき", "大好き", "love, very fond of", "Na-Adj", "[1]", "N5", "খুব পছন্দ / ভালোবাসা"),
    entry("します", "します", "する", "to do (polite)", "Verb", "[2]", "N5", "করা (ভদ্র)"),
    entry("した", "した", "する", "did", "Verb", "[0]", "N5", "করেছে"),
    entry("して", "して", "する", "doing (te-form)", "Verb", "[0]", "N5", "করে"),
    entry("する", "する", "する", "to do", "Verb", "[0]", "N5", "করা"),
    entry("あります", "あります", "ある", "there is, to have (polite)", "Verb", "[3]", "N5", "আছে (অপ্রাণীবাচক)"),
    entry("あった", "あった", "ある", "there was (inanimate)", "Verb", "[1]", "N5", "ছিল (অপ্রাণীবাচক)"),
    entry("ある", "ある", "ある", "to exist (inanimate), have", "Verb", "[1]", "N5", "থাকা / আছে"),
    entry("います", "います", "いる", "there is (animate, polite)", "Verb", "[2]", "N5", "আছে (প্রাণীবাচক)"),
    entry("いる", "いる", "いる", "to exist (animate)", "Verb", "[0]", "N5", "থাকা (প্রাণীবাচক)"),
    entry("降り始めた", "ふりはじめた", "降り始める", "began to fall (rain/snow)", "Verb", "[5]", "N4", "পড়তে শুরু করলো"),
    entry("降る", "ふる", "降る", "to fall (rain/snow)", "Verb", "[1]", "N5", "পড়া (বৃষ্টি/তুষার)"),
    entry("降って", "ふって", "降る", "falling (rain/snow)", "Verb", "[1]", "N5", "পড়ে"),
    entry("楽しみます", "たのしみます", "楽しむ", "to enjoy (polite)", "Verb", "[5]", "N4", "উপভোগ করা"),
    entry("楽しむ", "たのしむ", "楽しむ", "to enjoy", "Verb", "[3]", "N4", "উপভোগ করা"),
    entry("覚える", "おぼえる", "覚える", "to memorize, remember", "Verb", "[3]", "N5", "মনে রাখা / মুখস্থ করা"),

    // Adjectives & adverbs
    entry("新しい", "あたらしい", "新しい", "new, fresh", "I-Adj", "[4]", "N5", "নতুন"),
    entry("古い", "ふるい", "古い", "old (things)", "I-Adj", "[2]", "N5", "পুরনো"),
    entry("大きい", "おおきい", "大きい", "big, large", "I-Adj", "[3]", "N5", "বড়"),
    entry("小さい", "ちいさい", "小さい", "small, little", "I-Adj", "[3]", "N5", "ছোট"),
    entry("高い", "たかい", "高い", "high, expensive", "I-Adj", "[2]", "N5", "উঁচু / দামি"),
    entry("安い", "やすい", "安い", "cheap, inexpensive", "I-Adj", "[2]", "N5", "সস্তা"),
    entry("美味しい", "おいしい", "美味しい", "delicious, tasty", "I-Adj", "[3]", "N5", "সুস্বাদু"),
    entry("楽しい", "たのしい", "楽しい", "fun, enjoyable", "I-Adj", "[3]", "N5", "আনন্দদায়ক"),
    entry("嬉しい", "うれしい", "嬉しい", "happy, glad", "I-Adj", "[3]", "N4", "খুশি / আনন্দিত"),
    entry("忙しい", "いそがしい", "忙しい", "busy", "I-Adj", "[4]", "N5", "ব্যস্ত"),
    entry("難しい", "むずかしい", "難しい", "difficult, hard", "I-Adj", "[4]", "N5", "কঠিন"),
    entry("優しい", "やさしい", "優しい", "kind, gentle, easy", "I-Adj", "[3]", "N5", "সদয় / সহজ"),
    entry("温かい", "あたたかい", "温かい", "warm", "I-Adj", "[4]", "N5", "উষ্ণ"),
    entry("寒い", "さむい", "寒い", "cold (weather)", "I-Adj", "[2]", "N5", "ঠান্ডা (আবহাওয়া)"),
    entry("暑い", "あつい", "暑い", "hot (weather)", "I-Adj", "[2]", "N5", "গরম (আবহাওয়া)"),
    entry("静か", "しずか", "静か", "quiet, peaceful", "Na-Adj", "[1]", "N5", "নীরব / শান্ত"),
    entry("静かに", "しずかに", "静か", "quietly", "Na-Adj", "[1]", "N5", "নীরবে"),
    entry("きれい", "きれい", "綺麗", "pretty, clean", "Na-Adj", "[1]", "N5", "সুন্দর / পরিষ্কার"),
    entry("綺麗", "きれい", "綺麗", "pretty, clean", "Na-Adj", "[1]", "N5", "সুন্দর / পরিষ্কার"),
    entry("元気", "げんき", "元気", "energetic, healthy, well", "Na-Adj", "[1]", "N5", "প্রাণবন্ত / সুস্থ"),
    entry("丁寧", "ていねい", "丁寧", "polite, careful", "Na-Adj", "[1]", "N4", "ভদ্র / যত্নশীল"),
    entry("とても", "とても", "とても", "very, extremely", "Adverb", "[0]", "N5", "খুব / অত্যন্ত"),
    entry("すごく", "すごく", "すごい", "terribly, very much", "Adverb", "[2]", "N4", "দারুণ / অনেক"),
    entry("少し", "すこし", "少し", "a little, a bit", "Adverb", "[2]", "N5", "একটু / সামান্য"),
    entry("たくさん", "たくさん", "たくさん", "a lot, many", "Adverb", "[3]", "N5", "অনেক"),
    entry("いつも", "いつも", "いつも", "always, usually", "Adverb", "[1]", "N5", "সবসময়"),
    entry("時々", "ときどき", "時々", "sometimes", "Adverb", "[0]", "N5", "মাঝে মাঝে"),
    entry("もう", "もう", "もう", "already, soon, more", "Adverb", "[1]", "N5", "ইতিমধ্যে / আরও"),
    entry("まだ", "まだ", "まだ", "still, not yet", "Adverb", "[1]", "N5", "এখনো"),
    entry("よく", "よく", "よく", "often, well", "Adverb", "[1]", "N5", "প্রায়ই / ভালোভাবে"),
    entry("ゆっくり", "ゆっくり", "ゆっくり", "slowly, leisurely", "Adverb", "[3]", "N5", "ধীরে ধীরে / আরামে"),

    // Particles & copula
    entry("ですが", "ですが", "です", "is ~, however", "Copula", "", "N5", "তবে / কিন্তু"),
    entry("でした", "でした", "です", "was (polite)", "Copula", "", "N5", "ছিল (ভদ্র)"),
    entry("です", "です", "です", "is / am / are (polite copula)", "Copula", "", "N5", "হয় (ভদ্র ক্রিয়া)"),
    entry("ます", "ます", "ます", "polite verb ending", "Copula", "", "N5", "ভদ্র ক্রিয়া-শেষ"),
    entry("から", "から", "から", "from, because", "Particle", "", "N5", "থেকে / কারণ"),
    entry("まで", "まで", "まで", "until, as far as", "Particle", "", "N5", "পর্যন্ত"),
    entry("より", "より", "より", "than, rather than", "Particle", "", "N5", "চেয়ে"),
    entry("でも", "でも", "でも", "but, however, even", "Particle", "", "N5", "কিন্তু / তবে"),
    entry("けど", "けど", "けど", "although, but", "Particle", "", "N5", "যদিও / কিন্তু"),
    entry("では", "では", "では", "in / at (topic)", "Particle", "", "N5", "এখানে / তবে"),
    entry("には", "には", "には", "for / in (topic)", "Particle", "", "N4", "জন্য / এতে"),
    entry("は", "は", "は", "topic marker", "Particle", "", "N5", "বিষয় নির্দেশক"),
    entry("が", "が", "が", "subject marker", "Particle", "", "N5", "কর্তা নির্দেশক"),
    entry("を", "を", "を", "direct object marker", "Particle", "", "N5", "কর্ম নির্দেশক"),
    entry("に", "に", "に", "location / time / target marker", "Particle", "", "N5", "স্থান/সময় নির্দেশক"),
    entry("で", "で", "で", "means / location of action", "Particle", "", "N5", "মাধ্যম/স্থান নির্দেশক"),
    entry("へ", "へ", "へ", "direction toward", "Particle", "", "N5", "দিকে"),
    entry("と", "と", "と", "and / with / quotation", "Particle", "", "N5", "এবং / সাথে"),
    entry("の", "の", "の", "possessive / modifying particle", "Particle", "", "N5", "এর / সম্বন্ধ পদ"),
    entry("も", "も", "も", "also, too", "Particle", "", "N5", "ও / আরও"),
    entry("や", "や", "や", "and (non-exhaustive)", "Particle", "", "N5", "এবং ইত্যাদি"),
    entry("か", "か", "か", "question particle / or", "Particle", "", "N5", "প্রশ্নবোধক / অথবা"),
    entry("ね", "ね", "ね", "confirmation / isn't it?", "Particle", "", "N5", "তাই না?"),
    entry("よ", "よ", "よ", "emphasis / informing particle", "Particle", "", "N5", "জোর দেওয়ার কণা"),
  ).sortedByDescending { it.surface.length }

  private val lexiconMap: Map<String, LexiconEntry> = lexicon.associateBy { it.surface }

  private val punctuationChars = setOf('。', '、', '！', '？', '「', '」', '（', '）', '.', ',', '!', '?', '・', '…', ' ')

  fun lookupMeaningBn(baseForm: String, surface: String = baseForm): String =
    lexiconMap[baseForm]?.meaningBn?.ifBlank { null }
      ?: lexiconMap[surface]?.meaningBn?.ifBlank { null }
      ?: BengaliTranslations.wordToBn[baseForm]
      ?: BengaliTranslations.wordToBn[surface]
      ?: ""

  data class ParsedScriptLine(
    val speaker: String,
    val text: String,
    val timestampLabel: String? = null,
  )

  private val srtTimecodeRegex = Regex(
    """^\s*\d{1,2}:\d{2}(?::\d{2})?(?:[.,]\d{1,3})?\s*-->\s*\d{1,2}:\d{2}(?::\d{2})?(?:[.,]\d{1,3})?.*$""",
  )
  private val cueNumberRegex = Regex("""^\s*\d+\s*$""")
  private val leadingBracketTimeRegex = Regex("""^\s*[\[(]?(\d{1,2}:\d{2}(?::\d{2})?)[\])]?\s*""")
  private val rubyTagRegex = Regex("""<rt>.*?</rt>|<rp>.*?</rp>""", RegexOption.IGNORE_CASE)
  private val htmlTagRegex = Regex("""<[^>]+>""")
  private val bracketSpeakerRegex = Regex("""^\s*[【\[（(]([^】\]）)]{1,18})[】\]）)]\s*(.+)$""")

  fun cleanSubtitleOrTranscriptText(rawInput: String): List<String> {
    if (rawInput.isBlank()) return emptyList()
    val lines = rawInput.replace("\r\n", "\n").replace('\r', '\n').lines()
    val cleaned = mutableListOf<String>()
    for (raw in lines) {
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) continue
      if (trimmed.equals("WEBVTT", ignoreCase = true) ||
        trimmed.startsWith("WEBVTT ", ignoreCase = true) ||
        trimmed.startsWith("NOTE", ignoreCase = true) ||
        trimmed.startsWith("STYLE", ignoreCase = true) ||
        trimmed.startsWith("Kind:", ignoreCase = true) ||
        trimmed.startsWith("Language:", ignoreCase = true)
      ) {
        continue
      }
      if (cueNumberRegex.matches(trimmed) || srtTimecodeRegex.matches(trimmed)) {
        continue
      }
      val noRuby = rubyTagRegex.replace(trimmed, "")
      val noHtml = htmlTagRegex.replace(noRuby, "").trim()
      if (noHtml.isNotEmpty()) {
        cleaned.add(noHtml)
      }
    }
    return cleaned
  }

  fun parseSubtitleOrScriptLines(rawScript: String): List<ParsedScriptLine> {
    if (rawScript.isBlank()) return emptyList()
    val rawLines = rawScript.replace("\r\n", "\n").replace('\r', '\n').lines()
    val parsed = mutableListOf<ParsedScriptLine>()
    var pendingCueTimestamp: String? = null
    var lastSpeaker = "話者"

    for (raw in rawLines) {
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) continue
      if (trimmed.equals("WEBVTT", ignoreCase = true) ||
        trimmed.startsWith("WEBVTT ", ignoreCase = true) ||
        trimmed.startsWith("NOTE", ignoreCase = true) ||
        trimmed.startsWith("STYLE", ignoreCase = true) ||
        trimmed.startsWith("Kind:", ignoreCase = true) ||
        trimmed.startsWith("Language:", ignoreCase = true)
      ) {
        continue
      }
      if (cueNumberRegex.matches(trimmed)) continue
      if (srtTimecodeRegex.matches(trimmed)) {
        val startMatch = Regex("""(\d{1,2}:\d{2}(?::\d{2})?)""").find(trimmed)
        pendingCueTimestamp = startMatch?.groupValues?.get(1)?.let { ts ->
          val parts = ts.split(":")
          if (parts.size == 3 && parts[0] == "00") "${parts[1]}:${parts[2]}" else ts
        }
        continue
      }

      val noRuby = rubyTagRegex.replace(trimmed, "")
      var lineText = htmlTagRegex.replace(noRuby, "").trim()
      if (lineText.isEmpty()) continue

      var inlineTimestamp = pendingCueTimestamp
      pendingCueTimestamp = null
      val tsMatch = leadingBracketTimeRegex.find(lineText)
      if (tsMatch != null) {
        inlineTimestamp = tsMatch.groupValues[1]
        lineText = lineText.removeRange(tsMatch.range).trim()
      }
      if (lineText.isEmpty()) continue

      var speaker = lastSpeaker
      var body = lineText

      val bracketMatch = bracketSpeakerRegex.find(lineText)
      if (bracketMatch != null) {
        speaker = bracketMatch.groupValues[1].trim()
        body = bracketMatch.groupValues[2].trim()
        lastSpeaker = speaker
      } else {
        val colonIdx = lineText.indexOf(':').takeIf { it in 1..18 }
          ?: lineText.indexOf('：').takeIf { it in 1..18 }
        if (colonIdx != null) {
          val candidate = lineText.substring(0, colonIdx).trim()
          if (!candidate.all { it.isDigit() }) {
            speaker = candidate
            body = lineText.substring(colonIdx + 1).trim()
            lastSpeaker = speaker
          }
        }
      }

      if (body.isEmpty()) continue
      val sentences = splitIntoSentences(body).flatMap { sentence ->
        if (sentence.length > 72 && sentence.contains('、')) {
          splitLongClause(sentence)
        } else {
          listOf(sentence)
        }
      }

      sentences.forEachIndexed { idx, sentence ->
        if (sentence.any { !it.isWhitespace() && it !in punctuationChars }) {
          parsed.add(
            ParsedScriptLine(
              speaker = speaker,
              text = sentence,
              timestampLabel = if (idx == 0) inlineTimestamp else null,
            ),
          )
        }
      }
    }

    return parsed
  }

  private fun splitLongClause(sentence: String): List<String> {
    val parts = sentence.split('、')
    if (parts.size <= 1) return listOf(sentence)
    val merged = mutableListOf<String>()
    val current = StringBuilder()
    parts.forEachIndexed { index, part ->
      val segment = if (index < parts.lastIndex) "$part、" else part
      if (current.length + segment.length > 64 && current.isNotEmpty()) {
        merged.add(current.toString().trim())
        current.clear()
      }
      current.append(segment)
    }
    if (current.isNotEmpty()) merged.add(current.toString().trim())
    return merged
  }

  fun buildCustomPassage(
    rawTitle: String,
    rawText: String,
    id: String? = null,
    sourceSeries: String = "Custom Import",
    sourceUrl: String? = null,
    cachedSentenceTranslations: Map<String, Pair<String, String>> = emptyMap(),
  ): ImmersionPassage {
    val cleanedLines = cleanSubtitleOrTranscriptText(rawText)
    val normalizedText = cleanedLines.joinToString("\n")
    val passageId = id ?: "custom_${UUID.randomUUID().toString().take(8)}"
    val sentenceStrings = splitIntoSentences(normalizedText)
      .filter { line -> line.any { !it.isWhitespace() && it !in punctuationChars } }

    val sentences = sentenceStrings.mapIndexed { idx, sentenceStr ->
      val tokens = tokenizeSentence(sentenceStr, prefix = "${passageId}_s$idx")
      val kanaLine = tokens.joinToString("") { it.reading }
      val cached = cachedSentenceTranslations[sentenceStr]
      ImmersionSentence(
        id = "${passageId}_s$idx",
        passageId = passageId,
        japanese = sentenceStr,
        readingKana = kanaLine,
        english = cached?.first ?: "Custom pasted text • Tap 'AI EN + বাংলা' or tap any word.",
        bengali = cached?.second ?: "কাস্টম জাপানি পাঠ্য • 'AI EN + বাংলা' বা যেকোনো শব্দে ট্যাপ করুন।",
        grammarNote = null,
        tokens = tokens,
      )
    }

    val derivedTitle = rawTitle.trim().ifBlank {
      val firstLine = sentenceStrings.firstOrNull().orEmpty().take(16)
      if (firstLine.length == 16) "$firstLine…" else firstLine.ifBlank { "カスタム文章" }
    }

    return ImmersionPassage(
      id = passageId,
      titleJp = derivedTitle,
      titleEn = if (sourceSeries.contains("Hikidasu", ignoreCase = true)) {
        "Hikidasu Imported Script"
      } else {
        "Custom Pasted Text"
      },
      category = "Custom",
      jlptLevel = "Custom",
      estimatedMinutes = (normalizedText.length / 120).coerceIn(1, 15),
      heroDrawableKey = "tokyo_night",
      summaryEn = "Imported Japanese text (${normalizedText.length} characters, ${sentences.size} sentences).",
      summaryBn = "ইমপোর্ট করা জাপানি পাঠ্য (${sentences.size}টি বাক্য)। শব্দে ট্যাপ করে EN ও বাংলা অর্থ দেখুন।",
      sourceSeries = sourceSeries,
      sourceUrl = sourceUrl?.trim()?.takeIf { it.isNotBlank() },
      sentences = sentences,
    )
  }

  fun buildCustomEpisode(
    rawTitle: String,
    rawScript: String,
    sourceSeries: String = "Custom Script",
    sourceUrl: String? = null,
    id: String? = null,
    cachedSentenceTranslations: Map<String, Pair<String, String>> = emptyMap(),
  ): DialogueEpisode {
    val cleanScript = rawScript.trim()
    val episodeId = id ?: "cust_ep_${UUID.randomUUID().toString().take(8)}"
    val parsedLines = parseSubtitleOrScriptLines(cleanScript)

    val dialogueLines = parsedLines.mapIndexed { lineIndex, parsed ->
      val lineId = "${episodeId}_l$lineIndex"
      val tokens = tokenizeSentence(parsed.text, prefix = lineId)
      val kana = tokens.joinToString("") { it.reading }
      val cached = cachedSentenceTranslations[parsed.text]
      val secOffset = lineIndex * 5
      val mm = (secOffset / 60).toString().padStart(2, '0')
      val ss = (secOffset % 60).toString().padStart(2, '0')
      DialogueLine(
        id = lineId,
        speakerJp = parsed.speaker,
        speakerRole = if (sourceSeries.contains("Hikidasu", ignoreCase = true)) "Hikidasu" else "Custom",
        timestampLabel = parsed.timestampLabel ?: "$mm:$ss",
        durationMs = (parsed.text.length * 160L).coerceIn(3000L, 8000L),
        japanese = parsed.text,
        readingKana = kana,
        english = cached?.first ?: "Custom script line • Tap 'AI EN + বাংলা' or tap any word.",
        bengali = cached?.second ?: "কাস্টম সংলাপ • 'AI EN + বাংলা' বা শব্দে ট্যাপ করে অর্থ দেখুন।",
        nuanceNote = null,
        tokens = tokens,
      )
    }

    val safeTitle = rawTitle.trim().ifBlank {
      dialogueLines.firstOrNull()?.japanese?.take(14)?.plus("…") ?: "カスタム動画台本"
    }
    val hasUrl = !sourceUrl.isNullOrBlank()

    return DialogueEpisode(
      id = episodeId,
      titleJp = safeTitle,
      titleEn = if (sourceSeries.contains("Hikidasu", ignoreCase = true)) {
        "Hikidasu Script Import"
      } else {
        "Custom Immersion Script"
      },
      styleTag = if (hasUrl) "Video + Script" else "Custom Script",
      sourceSeries = sourceSeries.ifBlank { "Custom" },
      sourceUrl = sourceUrl?.trim()?.takeIf { it.isNotBlank() },
      mediaType = if (hasUrl) "Web Video / Link" else "Script",
      isCustom = true,
      settingJp = if (hasUrl) "外部リンク・字幕台本" else "カスタム台本",
      settingEn = sourceSeries.ifBlank { "Imported Immersion Script" },
      jlptLevel = "Custom",
      durationLabel = "${dialogueLines.size} lines",
      heroDrawableKey = if (sourceSeries.contains("Hikidasu", ignoreCase = true)) "kyoto_cafe" else "tokyo_night",
      lines = dialogueLines,
    )
  }

  fun splitIntoSentences(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val result = mutableListOf<String>()
    val current = StringBuilder()
    for (ch in text) {
      if (ch == '\r') continue
      if (ch == '\n') {
        val trimmed = current.toString().trim()
        if (trimmed.isNotEmpty()) result.add(trimmed)
        current.clear()
      } else {
        current.append(ch)
        if (ch == '。' || ch == '！' || ch == '？') {
          val trimmed = current.toString().trim()
          if (trimmed.isNotEmpty()) result.add(trimmed)
          current.clear()
        }
      }
    }
    val tail = current.toString().trim()
    if (tail.isNotEmpty()) result.add(tail)
    return result
  }

  fun tokenizeSentence(sentence: String, prefix: String = "tok"): List<JapaneseToken> {
    val tokens = mutableListOf<JapaneseToken>()
    var i = 0
    var tokenCounter = 0

    while (i < sentence.length) {
      val ch = sentence[i]

      if (ch.isWhitespace()) {
        i++
        continue
      }

      if (ch in punctuationChars) {
        tokens.add(
          JapaneseToken(
            id = "${prefix}_${tokenCounter++}",
            surface = ch.toString(),
            reading = ch.toString(),
            baseForm = ch.toString(),
            meaning = "",
            meaningBn = "",
            partOfSpeech = "Punctuation",
            pitchAccent = "",
            jlptLevel = "",
            hasKanji = false,
            isPunctuation = true,
          )
        )
        i++
        continue
      }

      var matched: LexiconEntry? = null
      val maxLen = minOf(12, sentence.length - i)
      for (len in maxLen downTo 1) {
        val candidate = sentence.substring(i, i + len)
        val entry = lexiconMap[candidate]
        if (entry != null) {
          matched = entry
          break
        }
      }

      if (matched != null) {
        val hasKanji = matched.surface.any(::isKanji)
        tokens.add(
          JapaneseToken(
            id = "${prefix}_${tokenCounter++}",
            surface = matched.surface,
            reading = matched.reading,
            baseForm = matched.baseForm,
            meaning = matched.meaning,
            meaningBn = matched.meaningBn,
            partOfSpeech = matched.pos,
            pitchAccent = matched.pitch,
            jlptLevel = matched.jlpt,
            hasKanji = hasKanji,
            isPunctuation = false,
          )
        )
        i += matched.surface.length
        continue
      }

      val script = scriptType(ch)
      var end = i + 1
      while (end < sentence.length) {
        val next = sentence[end]
        if (next in punctuationChars || next.isWhitespace()) break
        val nextScript = scriptType(next)
        if (nextScript != script) {
          if (script == ScriptType.KANJI && nextScript == ScriptType.HIRAGANA && !isSingleCharParticle(next)) {
            end++
            continue
          }
          break
        }
        if (script == ScriptType.HIRAGANA && end - i >= 2 && lexiconMap[sentence.substring(end, end + 1)]?.pos == "Particle") {
          break
        }
        end++
      }

      val slice = sentence.substring(i, end)
      val hasKanji = slice.any(::isKanji)
      val reading = when (script) {
        ScriptType.KATAKANA -> katakanaToHiragana(slice)
        ScriptType.HIRAGANA -> slice
        else -> slice
      }
      val pos = when (script) {
        ScriptType.KATAKANA -> "Loanword / Noun"
        ScriptType.KANJI -> "Vocabulary"
        ScriptType.HIRAGANA -> "Expression"
        ScriptType.ASCII -> "Alphanumeric"
      }
      val meaning = when (script) {
        ScriptType.KATAKANA -> "Katakana word (${kanaToRomaji(reading)})"
        ScriptType.KANJI -> "Custom kanji term (tap AI Lookup or Create Flashcard)"
        ScriptType.HIRAGANA -> "Hiragana phrase (${kanaToRomaji(reading)})"
        ScriptType.ASCII -> slice
      }
      val meaningBn = when (script) {
        ScriptType.KATAKANA -> "কাতাকানা শব্দ (${kanaToRomaji(reading)})"
        ScriptType.KANJI -> "কাস্টম কাঞ্জি শব্দ (AI লুকআপ ট্যাপ করুন)"
        ScriptType.HIRAGANA -> "হিরাগানা শব্দ (${kanaToRomaji(reading)})"
        ScriptType.ASCII -> slice
      }

      tokens.add(
        JapaneseToken(
          id = "${prefix}_${tokenCounter++}",
          surface = slice,
          reading = reading,
          baseForm = slice,
          meaning = meaning,
          meaningBn = meaningBn,
          partOfSpeech = pos,
          pitchAccent = "",
          jlptLevel = "Custom",
          hasKanji = hasKanji,
          isPunctuation = false,
        )
      )
      i = end
    }

    return tokens
  }

  private enum class ScriptType { KANJI, HIRAGANA, KATAKANA, ASCII }

  private fun isKanji(ch: Char): Boolean {
    val code = ch.code
    return code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF || ch == '々'
  }

  private fun isHiragana(ch: Char): Boolean = ch.code in 0x3040..0x309F

  private fun isKatakana(ch: Char): Boolean = ch.code in 0x30A0..0x30FF

  private fun scriptType(ch: Char): ScriptType = when {
    isKanji(ch) -> ScriptType.KANJI
    isHiragana(ch) -> ScriptType.HIRAGANA
    isKatakana(ch) -> ScriptType.KATAKANA
    else -> ScriptType.ASCII
  }

  private fun isSingleCharParticle(ch: Char): Boolean =
    ch in setOf('は', 'が', 'を', 'に', 'で', 'へ', 'と', 'の', 'も', 'や', 'か', 'ね', 'よ')

  fun katakanaToHiragana(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch.code in 0x30A1..0x30F6) {
        sb.append((ch.code - 0x60).toChar())
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun kanaToRomaji(rawKana: String): String {
    if (rawKana.isBlank()) return ""
    val hira = katakanaToHiragana(rawKana)
    val sb = StringBuilder()
    var i = 0
    while (i < hira.length) {
      val ch = hira[i]

      if (ch == 'っ' && i + 1 < hira.length) {
        val nextRomaji = lookupKanaChunk(hira, i + 1)?.first
        if (!nextRomaji.isNullOrEmpty()) {
          val first = nextRomaji.first()
          if (first.isLetter() && first !in setOf('a', 'i', 'u', 'e', 'o')) {
            sb.append(if (first == 'c') 't' else first)
          }
        }
        i++
        continue
      }

      if (ch == 'ー') {
        val last = sb.lastOrNull()
        if (last != null && last in setOf('a', 'i', 'u', 'e', 'o')) {
          sb.append(last)
        }
        i++
        continue
      }

      val match = lookupKanaChunk(hira, i)
      if (match != null) {
        sb.append(match.first)
        i += match.second
      } else {
        sb.append(ch)
        i++
      }
    }
    return sb.toString()
  }

  private fun lookupKanaChunk(hira: String, index: Int): Pair<String, Int>? {
    if (index + 1 < hira.length) {
      val two = hira.substring(index, index + 2)
      digraphMap[two]?.let { return it to 2 }
    }
    val one = hira.substring(index, index + 1)
    monographMap[one]?.let { return it to 1 }
    return null
  }

  private val digraphMap = mapOf(
    "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
    "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
    "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
    "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
    "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
    "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
    "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
    "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
    "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
    "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
    "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
    "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
    "てぃ" to "ti", "でぃ" to "di", "うぃ" to "wi", "うぇ" to "we",
  )

  private val monographMap = mapOf(
    "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
    "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
    "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
    "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
    "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
    "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
    "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
    "や" to "ya", "ゆ" to "yu", "よ" to "yo",
    "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
    "わ" to "wa", "を" to "o", "ん" to "n",
    "が" to "ga", "ぎ" to "gi", "ぐ" to "gu", "げ" to "ge", "ご" to "go",
    "ざ" to "za", "じ" to "ji", "ず" to "zu", "ぜ" to "ze", "ぞ" to "zo",
    "だ" to "da", "ぢ" to "ji", "づ" to "zu", "で" to "de", "ど" to "do",
    "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
    "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po",
    "ぁ" to "a", "ぃ" to "i", "ぅ" to "u", "ぇ" to "e", "ぉ" to "o",
  )
}
