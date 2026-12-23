package com.hamza.ai_keyboard.ime

/**
 * Small built-in word lists used by the suggestion strip in Phase 1.
 * Everything is offline. Nothing is learned and nothing is sent anywhere.
 */
object WordLists {

    private fun split(raw: List<String>): Set<String> = raw
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()

    private val englishWords = split(
        listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "i",
            "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
            "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
            "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
            "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
            "when", "make", "can", "like", "time", "just", "know", "take", "into", "your",
            "some", "could", "them", "see", "other", "than", "then", "now", "look", "only",
            "come", "its", "over", "think", "also", "back", "after", "use", "two", "how",
            "our", "work", "first", "well", "way", "even", "new", "want", "because", "any",
            "these", "give", "day", "most", "us", "is", "are", "was", "were", "been",
            "has", "had", "did", "does", "doing", "done", "am", "please", "thanks", "thank",
            "hi", "hello", "hey", "ok", "okay", "yes", "no", "maybe", "sure", "good", "bad",
            "great", "nice", "sorry", "help", "need", "going", "here", "there",
            "today", "tomorrow", "yesterday", "morning", "evening", "night", "week",
            "home", "school", "family", "friend", "phone", "message", "call", "send",
            "got", "made", "food", "water", "coffee", "tea", "rain", "sun",
            "city", "country", "people", "child", "children", "man", "woman", "boy", "girl",
        )
    )

    private val romanUrduWords = split(
        listOf(
            "aap", "main", "tum", "hum", "woh", "kya", "kyun", "kaise", "kyonki", "lekin",
            "abhi", "bas", "matlab", "nahi", "haan", "hai", "hain", "tha", "thi", "the",
            "ho", "kar", "karta", "karti", "karna", "karo", "kiya", "kia", "kuch", "sab",
            "bahut", "thoda", "zyada", "kam", "accha", "bura", "bada", "chhota", "naya",
            "purana", "andar", "bahar", "upar", "neeche", "paas", "door", "pehla", "sabse",
            "yeh", "is", "us", "un", "in", "jo", "jiska", "jis", "jab", "phir", "ab",
            "din", "raat", "subah", "shaam", "saal",
            "mahina", "hafte", "ghar", "kaam", "school", "dost", "bhai", "behen", "papa",
            "mummy", "beti", "beta", "pata", "jaan", "batao", "bataiye", "karo", "hoja",
            "ho gayi", "ho raha", "bilkul", "zaroor", "shayad",
            "chalo", "oye", "yaar", "phone", "message", "likho",
            "padho", "dekho", "sun", "bolo", "jo bhi", "sab kuch", "kuch bhi", "koi bhi",
            "ek", "do", "teen", "paanch", "das", "sau", "hazara", "saat", "nau",
            "paani", "khana", "chai",
            "meethi", "teekhi", "bari", "chhoti",
            "andha", "akela", "naukri", "paisa",
            "gaddi", "bus", "train", "flight", "hotel", "restaurant", "market", "bazaar",
            "sabzi", "faltu", "zaroori", "mazedaar", "sakht", "naram", "sundar", "khoob",
            "thora", "thori", "foran", "turant",
        )
    )

    private val urduWords = split(
        listOf(
            "ہے", "ہونگے", "تھا", "تھی", "تھے", "کہ", "کہیں", "کیا", "کیسے", "کیوں",
            "لیکن", "ابھی", "بس", "نہیں", "ہاں", "نہ", "میں", "تم", "وہ", "ہم",
            "یہ", "اس", "ان", "جو", "کسی", "کوئی", "کچھ", "سب", "بہت", "تھوڑا",
            "زیادہ", "کم", "اچھا", "برا", "بڑا", "چھوٹا", "نئے", "پُرا", "اندر", "بیر",
            "اوپر", "نیچے", "پاس", "دور", "پہلے", "آج", "کل", "رات",
            "صبح", "شام", "سال", "ماہ", "ہفتے", "گھر", "کام", "اسکول", "دوست", "بھائی",
            "بہن", "بابا", "ماما", "بیٹی", "بیٹا", "پتا", "جان", "بتائیں",
            "کریں", "کر", "کا", "کی", "کے", "نے", "کون", "کہاں", "کب", "کیسا",
            "کونسی", "کہا", "کرنا", "کرے", "کرتے", "کرتی",
            "گیا", "گئے",
            "آ", "آن", "لو", "دیکھو", "سنیں", "بتاؤ", "بولیں", "لیکھو", "پڑھو",
            "پانی", "کھانا", "چائے", "دودھ", "آم", "کیلا", "من",
            "مدینہ", "لہور", "لاہور", "کراچی", "اسلام آباد", "پشاور", "کوئٹہ",
            "بسٹا", "منزل", "مسجد", "دفتر", "شاپ", "بازار",
            "زیر", "درجہ", "سخت", "نرم", "خوبصورت", "دلکش", "غم", "خوشی", "شادی",
            "طلاق", "علاقہ", "شہر", "ملک", "لوگ", "بچہ", "بچے", "آدمی", "عورت", "لڑکا",
            "لڑکی", "ضروری", "شاید",
            "بیرا", "دل", "جگہ", "دیکھنا", "سننا", "کہنا", "کرنا", "جانا", "آنے",
            "چل", "چلو", "آؤ", "آیا", "آتی", "آئیں",
            "شاباش", "معذرت", "صاف",
        )
    )

    val byMode: Map<String, Set<String>> = mapOf(
        "en" to englishWords,
        "roman_urdu" to romanUrduWords,
        "ur" to urduWords,
    )

    /** Words that start with [prefix], shortest first so the most common word comes first. */
    fun suggestions(mode: String, prefix: String, limit: Int = 3): List<String> {
        val normalized = prefix.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()
        val words = byMode[mode] ?: emptySet()
        return words
            .filter { it.startsWith(normalized) }
            .sortedWith(compareBy({ it.length }, { it }))
            .take(limit)
    }

    /**
     * Splits the text at the last separator, so a suggestion replaces only the word
     * that is being typed and keeps the space before it.
     */
    fun splitWord(text: String): Pair<String, String> {
        for (separator in listOf(" ", "\n", "\t")) {
            val index = text.lastIndexOf(separator)
            if (index >= 0) return text.substring(0, index + 1) to text.substring(index + 1)
        }
        return "" to text
    }
}
