package com.hamza.ai_keyboard.ime

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale
import kotlinx.coroutines.withTimeoutOrNull
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.HorizontalDivider
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Design tokens: one spacing scale, two radii, one accent (emerald).
private object Kb {
    val Gap = 5.dp
    val PadH = 8.dp
    val PadV = 8.dp
    val RadiusKey = 12.dp
    val RadiusPanel = 18.dp
    val RadiusTile = 12.dp
}

private data class Palette(
    val bg: Color, val key: Color, val text: Color, val gray: Color,
    val keyHi: Color, val keyLo: Color, val edge: Color, val shadow: Color
)

private val DarkPalette = Palette(
    bg = Color(0xFF17181A), key = Color(0xFF2E2F33), text = Color.White, gray = Color(0xFFB8BCC4),
    keyHi = Color(0xFF3B3D43), keyLo = Color(0xFF28292D),
    edge = Color(0x1FFFFFFF), shadow = Color(0x99000000)
)
private val EmeraldPalette = Palette(
    bg = Color(0xFFF4F1E6), key = Color.White, text = Color(0xFF1D3529), gray = Color(0xFF5A6B60),
    keyHi = Color(0xFFFFFFFF), keyLo = Color(0xFFEDE9DC),
    edge = Color(0x14000000), shadow = Color(0x337A6A45)
)
private val NeonPalette = Palette(
    bg = Color(0xFF160B2E), key = Color(0xFF2A1454), text = Color(0xFFF0E6FF), gray = Color(0xFFB9A8D9),
    keyHi = Color(0xFF37196C), keyLo = Color(0xFF221043),
    edge = Color(0x33C9A8FF), shadow = Color(0x99000000)
)

private var P: Palette = DarkPalette
private var VibrationOn: Boolean = true

private val Emerald = Color(0xFF0E7A5C)
private val EmeraldLo = Color(0xFF0A6349)
private val EmeraldHi = Color(0xFF12A37C)
private val White = Color.White

private enum class Lang(val label: String, val latin: Boolean) {
    EN("English", true),
    ROMAN("Roman Urdu", true),
    URDU("اردو", false),
    AR("العربية", false),
    HI("हिन्दी", false),
    PS("پښتو", false),
    PA("پنجابی", false),
    DE("Deutsch", true),
    ZH("中文", true),
    FR("Français", true),
    ES("Español", true)
}

// Toolbar and AI panel words in the selected keyboard language.
private data class LStrings(
    val translate: String, val improve: String, val expand: String,
    val shorten: String, val summarize: String, val reply: String,
    val mic: String, val listening: String, val suno: String, val stop: String,
    val swipe: String, val swipeOn: String, val edit: String, val restore: String,
    val insert: String, val close: String, val thinking: String,
    val tapReply: String, val jawab: String, val tone: String,
    val friendly: String, val professional: String, val formal: String
)

private val EnStrings = LStrings(
    translate = "✨ AI", improve = "✍️ Improve", expand = "📝 Expand",
    shorten = "✂️ Shorten", summarize = "📌 Summarize", reply = "💬 Reply",
    mic = "🎤 Mic", listening = "🔴 Listening", suno = "🔊 Suno",
    stop = "⏹️ Stop", swipe = "👆 Swipe", swipeOn = "👆 Swipe ON",
    edit = "✏️ Edit", restore = "↩ Restore", insert = "Insert", close = "Close",
    thinking = "AI is thinking…", tapReply = "Tap the reply you like:",
    jawab = "🎯 Reply:", tone = "🎭 Tone:",
    friendly = "Friendly", professional = "Professional", formal = "Formal"
)

private val L10n: Map<Lang, LStrings> = mapOf(
    Lang.EN to EnStrings,
    Lang.ROMAN to EnStrings.copy(
        improve = "✍️ Behtar", expand = "📝 Lamba", shorten = "✂️ Chhota",
        summarize = "📌 Khulasa", reply = "💬 Jawab", listening = "🔴 Sun raha",
        stop = "⏹️ Roko", restore = "↩ Wapas", insert = "Laga do", close = "Band",
        thinking = "AI soch raha hai…",
        tapReply = "Jo reply pasand aye, us par tap karo:", jawab = "🎯 Jawab:"
    ),
    Lang.URDU to EnStrings.copy(
        improve = "✍️ بہتر", expand = "📝 لمبا", shorten = "✂️ مختصر",
        summarize = "📌 خلاصہ", reply = "💬 جواب", mic = "🎤 مائیک",
        listening = "🔴 سن رہا ہے", suno = "🔊 سنو", stop = "⏹️ روکو",
        swipe = "👆 سوائپ", swipeOn = "👆 سوائپ آن", edit = "✏️ ایڈٹ",
        restore = "↩ واپس", insert = "لگائیں", close = "بند کریں",
        thinking = "AI سوچ رہا ہے…", tapReply = "پسندیدہ جواب پر ٹیپ کریں:",
        jawab = "🎯 جواب:", tone = "🎭 لہجہ:", friendly = "دوستانہ",
        professional = "پیشہ ورانہ", formal = "رسمی"
    ),
    Lang.AR to EnStrings.copy(
        improve = "✍️ تحسين", expand = "📝 توسيع", shorten = "✂️ تقصير",
        summarize = "📌 تلخيص", reply = "💬 رد", mic = "🎤 ميكروفون",
        listening = "🔴 يستمع", suno = "🔊 نطق", stop = "⏹️ إيقاف",
        swipe = "👆 سحب", swipeOn = "👆 السحب مفعل", edit = "✏️ تحرير",
        restore = "↩ استرجاع", insert = "إدراج", close = "إغلاق",
        thinking = "AI يفكر…", tapReply = "اضغط على الرد المناسب:",
        jawab = "🎯 الرد:", tone = "🎭 النبرة:", friendly = "ودي",
        professional = "مهني", formal = "رسمي"
    ),
    Lang.HI to EnStrings.copy(
        improve = "✍️ सुधार", expand = "📝 लंबा", shorten = "✂️ छोटा",
        summarize = "📌 सारांश", reply = "💬 जवाब", mic = "🎤 माइक",
        listening = "🔴 सुन रहा है", suno = "🔊 सुनो", stop = "⏹️ रोको",
        swipe = "👆 स्वाइप", swipeOn = "👆 स्वाइप ऑन", edit = "✏️ एडिट",
        restore = "↩ वापस", insert = "लगाएँ", close = "बंद करें",
        thinking = "AI सोच रहा है…", tapReply = "पसंदीदा जवाब पर टैप करें:",
        jawab = "🎯 जवाब:", tone = "🎭 लहजा:", friendly = "दोस्ताना",
        professional = "प्रोफेशनल", formal = "औपचारिक"
    ),
    Lang.PS to EnStrings.copy(
        improve = "✍️ ښه کول", expand = "📝 اوږدول", shorten = "✂️ لنډول",
        summarize = "📌 لنډیز", reply = "💬 ځواب", mic = "🎤 مایک",
        listening = "🔴 اوره", suno = "🔊 لوستل", stop = "⏹️ ودرول",
        swipe = "👆 سویپ", swipeOn = "👆 سویپ آن", edit = "✏️ سمول",
        restore = "↩ بیرته", insert = "نښلول", close = "بندول",
        thinking = "AI فکر کوي…", tapReply = "خوښ ځواب ټپ کړئ:",
        jawab = "🎯 ځواب:", tone = "🎭 لحن:", friendly = "ملګری",
        professional = "مسلکي", formal = "رسمي"
    ),
    Lang.PA to EnStrings.copy(
        improve = "✍️ بہتر", expand = "📝 لمبا", shorten = "✂️ چھوٹا",
        summarize = "📌 خلاصہ", reply = "💬 جواب", mic = "🎤 مائیک",
        listening = "🔴 سن رہیا اے", suno = "🔊 سنو", stop = "⏹️ روکو",
        swipe = "👆 سوائپ", swipeOn = "👆 سوائپ آن", edit = "✏️ ایڈٹ",
        restore = "↩ واپس", insert = "لاؤ", close = "بند کرو",
        thinking = "AI سوچدا اے…", tapReply = "پسند آلا جواب ٹیپ کرو:",
        jawab = "🎯 جواب:", tone = "🎭 لہجہ:", friendly = "دوستانہ",
        professional = "پیشہ ورانہ", formal = "رسمی"
    ),
    Lang.DE to EnStrings.copy(
        translate = "✨ KI", improve = "✍️ Verbessern", expand = "📝 Erweitern",
        shorten = "✂️ Kürzen", summarize = "📌 Zusammenfassen", reply = "💬 Antworten",
        mic = "🎤 Mikro", listening = "🔴 Hört zu", suno = "🔊 Vorlesen",
        stop = "⏹️ Stopp", swipe = "👆 Wischen", swipeOn = "👆 Wischen AN",
        edit = "✏️ Bearbeiten", restore = "↩ Zurück", insert = "Einfügen",
        close = "Schließen", thinking = "KI denkt nach…",
        tapReply = "Tippe auf die passende Antwort:", jawab = "🎯 Antwort:",
        tone = "🎭 Ton:", friendly = "Freundlich", professional = "Professionell",
        formal = "Formell"
    ),
    Lang.ZH to EnStrings.copy(
        improve = "✍️ 润色", expand = "📝 扩写", shorten = "✂️ 缩短",
        summarize = "📌 总结", reply = "💬 回复", mic = "🎤 语音",
        listening = "🔴 正在听", suno = "🔊 朗读", stop = "⏹️ 停止",
        swipe = "👆 滑动输入", swipeOn = "👆 滑动开启", edit = "✏️ 编辑",
        restore = "↩ 还原", insert = "插入", close = "关闭",
        thinking = "AI 思考中…", tapReply = "点选你喜欢的回复:",
        jawab = "🎯 回复:", tone = "🎭 语气:", friendly = "友好",
        professional = "专业", formal = "正式"
    ),
    Lang.FR to EnStrings.copy(
        translate = "✨ IA", improve = "✍️ Améliorer", expand = "📝 Développer",
        shorten = "✂️ Raccourcir", summarize = "📌 Résumer", reply = "💬 Répondre",
        mic = "🎤 Micro", listening = "🔴 Écoute", suno = "🔊 Lire",
        stop = "⏹️ Stop", swipe = "👆 Glisser", swipeOn = "👆 Glisser ON",
        edit = "✏️ Modifier", restore = "↩ Annuler", insert = "Insérer",
        close = "Fermer", thinking = "L'IA réfléchit…",
        tapReply = "Touche la réponse souhaitée :", jawab = "🎯 Réponse:",
        tone = "🎭 Ton:", friendly = "Amical", professional = "Professionnel",
        formal = "Formel"
    ),
    Lang.ES to EnStrings.copy(
        translate = "✨ IA", improve = "✍️ Mejorar", expand = "📝 Ampliar",
        shorten = "✂️ Acortar", summarize = "📌 Resumir", reply = "💬 Responder",
        mic = "🎤 Micró", listening = "🔴 Escuchando", suno = "🔊 Leer",
        stop = "⏹️ Parar", swipe = "👆 Deslizar", swipeOn = "👆 Deslizar ON",
        edit = "✏️ Editar", restore = "↩ Deshacer", insert = "Insertar",
        close = "Cerrar", thinking = "La IA piensa…",
        tapReply = "Toca la respuesta que te guste:", jawab = "🎯 Respuesta:",
        tone = "🎭 Tono:", friendly = "Amistoso", professional = "Profesional",
        formal = "Formal"
    )
)

// Key rows for script languages (Urdu, Arabic, Hindi, Pashto, Punjabi).
private fun scriptRowsFor(lang: Lang): List<List<String>>? = when (lang) {
    Lang.URDU -> listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ہ", "خ", "ح"),
        listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
        listOf("ج", "چ", "ط", "ز", "ر", "ذ", "ڈ", "د", "پ"),
        listOf("و", "ڑ", "ے", "گ", "ھ", "ں", "ؤ", "ئ", "آ", "۔")
    )
    Lang.AR -> listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
        listOf("ط", "ذ", "ئ", "ء", "ؤ", "ر", "ى", "ة", "و", "ز"),
        listOf("ظ", "د", "ج", "ح", "خ", "ڤ", "ٱ", "إ", "أ", "آ")
    )
    Lang.HI -> listOf(
        listOf("अ", "आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ"),
        listOf("क", "ख", "ग", "घ", "ङ", "च", "छ", "ज", "झ", "ञ"),
        listOf("ट", "ठ", "ड", "ढ", "ण", "त", "थ", "द", "ध", "न"),
        listOf("प", "फ", "ब", "भ", "म", "य", "र", "ल", "व", "श")
    )
    Lang.PS -> listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"),
        listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
        listOf("ج", "چ", "ط", "ز", "ر", "ذ", "ډ", "د", "پ", "ټ"),
        listOf("و", "ړ", "ې", "ۍ", "ګ", "ڼ", "ځ", "څ", "ږ", "ښ")
    )
    Lang.PA -> listOf(
        listOf("ا", "ب", "پ", "ت", "ٹ", "ث", "ج", "چ", "ح", "خ"),
        listOf("د", "ڈ", "ذ", "ر", "ڑ", "ز", "ژ", "س", "ش", "ص"),
        listOf("ض", "ط", "ظ", "ع", "غ", "ف", "ق", "ک", "گ", "ل"),
        listOf("م", "ن", "ں", "و", "ہ", "ھ", "ء", "ی", "ے", "آ")
    )
    else -> null
}

// Suggestions: 3 different words, never the word already typed.
private fun suggestWords(language: Lang, typed: String): List<String> {
    val list = (wordlists[language] ?: emptyList()) + (extraWords[language] ?: emptyList())
    val seen = HashSet<String>()
    val out = ArrayList<String>()
    val exclude = typed.lowercase()
    fun add(word: String) {
        val key = word.lowercase()
        if (word.isNotEmpty() && key != exclude && seen.add(key) && out.size < 3) out.add(word)
    }
    if (typed.isNotEmpty()) {
        list.filter { it.startsWith(typed, true) && !it.equals(typed, true) }.forEach { add(it) }
        if (out.size < 3) {
            list.filter { it.contains(typed, true) && !it.equals(typed, true) }.forEach { add(it) }
        }
    }
    if (out.size < 3) list.forEach { add(it) }
    return out
}

private fun targetName(code: String): String = when (code) {
    "roman" -> "Roman Urdu (Urdu written in English letters, like: bhai kal ana hai). " +
        "Do NOT use Urdu script and do NOT use Hindi words."
    "urdu" -> "Urdu script (Pakistani Urdu, Nastaliq style words). " +
        "Do NOT use Hindi/Devanagari script."
    "ar" -> "Arabic (Modern Standard Arabic)"
    "hi" -> "Hindi (Devanagari script)"
    "ps" -> "Pashto"
    "pa" -> "Punjabi (Shahmukhi script)"
    "de" -> "German"
    "zh" -> "Chinese (Simplified)"
    "fr" -> "French"
    "es" -> "Spanish"
    else -> "natural English"
}

private fun targetShortName(code: String): String = when (code) {
    "roman" -> "Roman Urdu (English letters)"
    "urdu" -> "Urdu script"
    "ar" -> "Arabic"
    "hi" -> "Hindi"
    "ps" -> "Pashto"
    "pa" -> "Punjabi"
    "de" -> "German"
    "zh" -> "Chinese"
    "fr" -> "French"
    "es" -> "Spanish"
    else -> "English"
}

private val targetOptions = listOf(
    "en" to "English", "roman" to "Roman", "urdu" to "اردو", "ar" to "العربية",
    "hi" to "हिन्दी", "ps" to "پښتو", "pa" to "پنجابی", "de" to "German",
    "zh" to "中文", "fr" to "Français", "es" to "Español"
)

private enum class Mode { LETTERS, SYMBOLS, EMOJI, CLIPBOARD, EDIT }
private enum class ShiftState { OFF, SHIFT, CAPS }

private sealed class Act {
    data class Char(val text: String) : Act()
    object Shift : Act()
    object Backspace : Act()
    object Symbols : Act()
    object Letters : Act()
    object Emoji : Act()
    object Globe : Act()
    object Space : Act()
    object Enter : Act()
    object Hide : Act()
}

private data class KeySpec(val label: String, val act: Act, val weight: Float = 1f)

// Latest key callbacks, refreshed whenever KeyboardScreen composes
private object KeyHandlers {
    var onKey: (Act) -> Unit = {}
    var cycleLang: (Int) -> Unit = {}
    var version by mutableStateOf(0)
}

private val emojis = listOf(
    "😀", "😂", "🥰", "😍", "😎", "🤔", "😢", "😡",
    "👍", "👏", "🙏", "❤️", "🔥", "🎉", "✨", "💯",
    "😴", "🤲", "🫶", "👌", "✌️", "🤝", "💪", "🙌",
    "🌙", "⭐", "☀️", "🌧️", "🍵", "🍔", "🍕", "🎂",
    "⚽", "🏏", "🚗", "✈️", "🏠", "📱", "💻", "📚",
    "✅", "❌", "⚠️", "❓", "❗", "💬", "📌", "🔔"
)

private val wordlists = mapOf(
    Lang.EN to listOf("the", "and", "you", "that", "have", "for", "with", "this", "will", "your", "from", "they", "know", "want", "good", "much", "some", "time", "very", "when", "come", "here", "just", "like", "long", "make", "many", "more", "only", "over", "such", "take", "than", "them", "well", "were", "hello", "thanks", "please", "yes", "no", "okay", "today", "tomorrow", "morning", "night", "friend", "brother", "sister", "mother", "father", "home", "work", "school", "phone", "message", "call", "meet", "love", "happy", "great", "nice", "best", "new", "old", "big", "small"),
    Lang.ROMAN to listOf("pakka", "saccha", "bachha", "hai", "hain", "kya", "aur", "mera", "meri", "tum", "aap", "hum", "yeh", "woh", "nahi", "acha", "theek", "kal", "aaj", "abhi", "bhai", "dost", "ghar", "kaam", "baat", "salam", "shukriya", "meharbani", "zaroor", "bilkul", "shayad", "kyun", "kahan", "kab", "kaise", "kitna", "bohat", "thoda", "zyada", "pehle", "baad", "phir", "lekin", "magar", "agar", "toh", "bhi", "hi", "na", "kar", "karo", "karna", "ho", "hoga", "tha", "thi", "gaya", "aya", "raha", "rahi", "chahiye", "sakta", "sakti"),
    Lang.URDU to listOf("ہے", "ہیں", "کیا", "اور", "میرا", "میری", "تم", "آپ", "ہم", "یہ", "وہ", "نہیں", "اچھا", "ٹھیک", "کل", "آج", "ابھی", "بھائی", "دوست", "گھر", "کام", "بات", "سلام", "شکریہ", "ضرور", "بالکل", "شاید", "کیوں", "کہاں", "کب", "کیسے", "کتنا", "بہت", "تھوڑا", "زیادہ", "پہلے", "بعد", "پھر", "لیکن", "اگر", "بھی", "کر", "کرو", "کرنا", "ہو", "ہوگا", "تھا", "تھی", "گیا", "آیا", "رہا", "چاہیے")
)

private val extraWords = mapOf(
    Lang.EN to listOf("about","after","again","all","also","always","another","any","ask","back","because","been","before","being","between","both","but","buy","can","could","day","did","does","doing","done","down","each","even","every","feel","find","first","food","free","get","give","going","gone","got","had","has","her","him","his","how","into","its","keep","kind","last","later","let","life","little","look","made","man","may","mean","might","money","most","move","must","name","need","never","next","not","now","number","off","often","once","one","other","our","out","own","part","people","place","point","put","read","really","right","room","same","say","see","seem","she","should","show","side","since","sit","something","soon","sorry","still","sure","tell","thing","think","those","three","through","too","try","turn","two","under","until","upon","use","used","wait","walk","water","way","week","what","where","which","while","who","why","without","word","world","would","write","year","young","welcome","congratulations","birthday","afternoon","care","miss","computer","keyboard","mobile","internet","office","meeting","project","application","developer","software","thank","book","letter",
        "able", "above", "accept", "across", "act", "add", "address", "adult", "advice", "afraid", "age",
        "agree", "ahead", "air", "allow", "almost", "alone", "along", "already", "among", "amount",
        "ancient", "animal", "answer", "anyone", "anything", "appear", "apple", "apply", "area", "argue",
        "arm", "around", "arrive", "art", "asleep", "attack", "attempt", "attention", "aunt", "autumn",
        "avoid", "awake", "away", "baby", "bad", "bag", "ball", "bank", "bar", "base", "basket", "bath",
        "beach", "bear", "beat", "beautiful", "become", "bed", "bee", "begin", "behind", "believe", "bell",
        "belong", "below", "belt", "bench", "better", "bill", "bird", "birth", "bite", "black", "blame",
        "blank", "blind", "block", "blood", "blow", "blue", "board", "boat", "body", "boil", "bone",
        "border", "born", "borrow", "boss", "bottle", "bottom", "bowl", "box", "boy", "brain", "branch",
        "brave", "bread", "break", "breakfast", "breath", "bridge", "bright", "bring", "broad", "brown",
        "brush", "build", "burn", "busy", "butter", "button", "cake", "calm", "camera", "camp", "candle",
        "capital", "car", "card", "careful", "carry", "case", "cash", "castle", "catch", "cause", "ceiling",
        "cell", "center", "century", "certain", "chain", "chair", "chalk", "chance", "change", "cheap",
        "check", "cheese", "chicken", "chief", "child", "choice", "choose", "church", "circle", "city",
        "class", "clean", "clear", "clever", "climb", "clock", "close", "cloth", "cloud", "club", "coast",
        "coat", "coffee", "coin", "cold", "collect", "college", "color", "comb", "comfort", "common",
        "company", "compare", "complete", "concern", "condition", "confirm", "connect", "consider",
        "contain", "continue", "control", "cook", "cool", "copy", "corn", "corner", "correct", "cost",
        "count", "country", "couple", "courage", "course", "court", "cover", "cow", "crack", "craft",
        "crash", "crazy", "cream", "create", "credit", "crime", "cross", "crowd", "cry", "cup", "cure",
        "curious", "current", "curtain", "custom", "customer", "cut", "cycle", "dad", "damage", "dance",
        "danger", "dark", "date", "daughter", "dead", "deal", "dear", "death", "debate", "debt", "decide",
        "deep", "deer", "defend", "degree", "delay", "deliver", "demand", "depend", "describe", "desert",
        "design", "desk", "destroy", "detail", "develop", "device", "die", "difference", "difficult",
        "dinner", "direction", "dirty", "discover", "dish", "distance", "divide", "doctor", "dog", "dollar",
        "door", "double", "doubt", "draw", "dream", "dress", "drink", "drive", "drop", "dry", "duck",
        "during", "dust", "duty", "ear", "early", "earn", "earth", "east", "easy", "eat", "edge",
        "education", "effect", "effort", "egg", "eight", "either", "electric", "else", "empty", "end",
        "enemy", "energy", "engine", "enjoy", "enough", "enter", "entire", "equal", "escape", "evening",
        "event", "ever", "everyone", "everything", "exact", "example", "excellent", "except", "exchange",
        "excited", "exercise", "exist", "expect", "expensive", "experience", "explain", "express", "extra",
        "eye", "face", "fact", "factory", "fail", "fair", "fall", "family", "famous", "far", "farm",
        "fashion", "fast", "fault", "fear", "feed", "female", "fence", "few", "field", "fight", "figure",
        "fill", "film", "final", "fine", "finger", "finish", "fire", "fish", "fit", "five", "fix", "flag",
        "flat", "flight", "floor", "flower", "fly", "focus", "fold", "follow", "foot", "force", "forest",
        "forget", "fork", "form", "forward", "four", "fresh", "front", "fruit", "full", "fun", "funny",
        "future", "game", "garden", "gas", "gate", "gather", "general", "gentle", "gift", "girl", "glad",
        "glass", "go", "goal", "gold", "goodbye", "government", "grade", "grand", "grass", "gray", "green",
        "ground", "group", "grow", "guard", "guess", "guest", "guide", "gun", "habit", "hair", "half",
        "hall", "hand", "hang", "happen", "hard", "hat", "hate", "head", "health", "hear", "heart", "heat",
        "heavy", "height", "help", "hen", "hide", "high", "hill", "history", "hit", "hold", "hole",
        "holiday", "honest", "hope", "horse", "hospital", "hot", "hotel", "hour", "house", "human",
        "hungry", "hunt", "hurry", "hurt", "husband", "ice", "idea", "if", "ill", "imagine", "important",
        "improve", "include", "increase", "indeed", "industry", "inside", "instead", "interest", "invent",
        "invite", "iron", "island", "issue", "item", "jacket", "job", "join", "joke", "journey", "joy",
        "judge", "juice", "jump", "key", "kick", "kid", "kill", "king", "kitchen", "knee", "knife", "knock",
        "lady", "lake", "lamp", "land", "language", "large", "late", "laugh", "law", "lay", "lazy", "lead",
        "leaf", "learn", "leave", "left", "leg", "lend", "length", "less", "lesson", "library", "lie",
        "lift", "light", "line", "lion", "lip", "list", "listen", "live", "load", "local", "lock", "lonely",
        "lose", "lot", "loud", "low", "luck", "lunch", "machine", "mad", "mail", "main", "map", "march",
        "mark", "market", "marry", "match", "matter", "meal", "meat", "medicine", "member", "memory",
        "mention", "metal", "middle", "milk", "mind", "mine", "minute", "mirror", "mistake", "mix", "model",
        "modern", "moment", "month", "moon", "mountain", "mouth", "movie", "music", "narrow", "nation",
        "nature", "near", "neck", "neighbor", "news", "nobody", "noise", "none", "noon", "north", "nose",
        "note", "nothing", "notice", "nurse", "obey", "object", "ocean", "offer", "oil", "open", "opposite",
        "orange", "order", "outside", "oven", "owe", "owner", "page", "pain", "paint", "pair", "paper",
        "parent", "park", "party", "pass", "past", "path", "pay", "peace", "pen", "pencil", "perfect",
        "perhaps", "person", "pet", "photo", "pick", "picture", "piece", "pig", "pink", "plan", "plant",
        "plate", "play", "pocket", "police", "poor", "popular", "position", "possible", "post", "pot",
        "potato", "pound", "power", "practice", "prepare", "present", "pretty", "price", "print", "prize",
        "problem", "produce", "promise", "proper", "protect", "proud", "prove", "pull", "push", "quarter",
        "queen", "question", "quick", "quiet", "quite", "race", "radio", "rain", "raise", "reach", "ready",
        "real", "reason", "receive", "record", "red", "remember", "repeat", "reply", "report", "rest",
        "return", "rice", "rich", "ride", "ring", "rise", "river", "road", "rock", "roll", "roof", "root",
        "rope", "round", "row", "rule", "run", "sad", "safe", "sail", "salt", "sand", "save", "scale",
        "science", "sea", "search", "season", "seat", "second", "secret", "sell", "send", "sense",
        "sentence", "separate", "serious", "serve", "set", "seven", "several", "shake", "shape", "share",
        "sharp", "sheep", "sheet", "shelf", "shine", "ship", "shirt", "shoe", "shop", "short", "shoulder",
        "shout", "sick", "sign", "silent", "silver", "simple", "sing", "single", "six", "size", "skin",
        "skirt", "sky", "sleep", "slow", "smart", "smell", "smile", "smoke", "snow", "soft", "soil",
        "soldier", "solve", "son", "song", "sound", "soup", "south", "space", "speak", "special", "speed",
        "spell", "spend", "sport", "spring", "square", "stand", "star", "start", "state", "station", "stay",
        "steal", "step", "stick", "stone", "stop", "store", "storm", "story", "straight", "strange",
        "street", "strong", "student", "study", "stupid", "subject", "success", "sudden", "sugar", "summer",
        "sun", "supper", "support", "suppose", "surprise", "sweet", "swim", "system", "table", "tail",
        "talk", "tall", "taste", "tax", "teach", "team", "tear", "ten", "tent", "test", "their", "then",
        "there", "these", "thick", "thin", "third", "thirsty", "though", "thought", "thousand", "throat",
        "throw", "thumb", "ticket", "tie", "tight", "tired", "title", "together", "tonight", "tooth", "top",
        "touch", "town", "toy", "track", "trade", "travel", "tree", "trip", "trouble", "true", "trust",
        "truth", "twice", "type", "uncle", "understand", "unit", "up", "usual", "valley", "value",
        "vegetable", "village", "visit", "voice", "wake", "wall", "war", "warm", "wash", "waste", "watch",
        "wave", "weak", "wear", "weather", "weight", "west", "wet", "wheel", "white", "whole", "wide",
        "wife", "wild", "win", "wind", "window", "wine", "winter", "wish", "woman", "wonder", "wood",
        "worry", "wrong", "yard", "yellow", "yet",),
    Lang.ROMAN to listOf("ammi","abbu","behan","beta","beti","baba","mama","chacha","khala","phupho","subah","sham","raat","din","hafta","mahina","saal","waqt","der","jaldi","khana","pani","chai","roti","salan","chawal","gosht","sabzi","phal","doodh","school","college","daftar","bazar","sheher","gaon","mohalla","gali","sarak","mobile","phone","message","call","tasveer","video","internet","computer","keyboard","bura","bara","chota","naya","purana","garam","thanda","mushkil","asan","khush","udas","thaka","bimar","mazboot","kamzor","tez","ahista","ana","jana","peena","sona","uthna","bethna","chalna","dorna","likhna","parhna","sunna","bolna","dekhna","samajhna","sochna","chahna","dena","lena","mubarak","salgirah","khushi","gham","mohabbat","dosti","rishta","shadi","bacha","paisa","rupay","mehnga","sasta","qimat","dukan","cheez","saman","kapre",
        "ab", "abu", "achha", "achi", "achhay", "ada", "adab", "adhura", "afsos", "agha", "aisa", "aisi",
        "aisy", "aitraaz", "aja", "ajao", "aj", "akela", "akhbar", "akhri", "alag", "almari", "aman",
        "ameer", "andar", "anda", "andaaza", "ankh", "ap", "apna", "apne", "apni", "aqal", "arman", "asaan",
        "asal", "asli", "asman", "aaye", "aayi", "azaad", "bachay", "bache", "bachi", "bacho", "badal",
        "badla", "bagh", "bagair", "bahar", "bahut", "baith", "baitho", "baja", "bajao", "bakwas", "bal",
        "balkay", "band", "bandh", "bandho", "ban", "banao", "bar", "barish", "bas", "basera", "batao",
        "bataiye", "bazaar", "be", "bech", "bechara", "behtar", "bekar", "bewaqoof", "bhen", "bhook",
        "bimaar", "bis", "bisat", "bol", "bolo", "bori", "burai", "bus", "chala", "chalak", "chalo",
        "chamak", "chand", "chanda", "chhota", "chhoti", "chhutti", "chup", "chupke", "dafa", "dagar",
        "dair", "dak", "dakhil", "dala", "dalo", "dam", "damagh", "dar", "dard", "dare", "darna", "darwaza",
        "das", "de", "dekh", "dekha", "dekho", "denge", "dhoka", "dil", "dimagh", "dua", "dudh", "dunia",
        "dur", "duri", "ek", "elaaj", "email", "fajar", "fakhr", "faida", "fail", "family", "farak", "farz",
        "fatah", "fikr", "fikar", "filhal", "film", "fizool", "foj", "foran", "frishtay", "gaddi", "gadi",
        "galti", "garib", "gari", "ghuma", "ghumao", "ghusa", "gila", "ginti", "gir", "girna", "gool",
        "gussa", "haan", "hafiz", "hafza", "hafte", "haji", "hak", "hal", "halat", "halka", "hall", "hamla",
        "haq", "har", "haram", "hasna", "hath", "hathi", "hawa", "haye", "hazar", "hazra", "he", "hissa",
        "hisab", "hogi", "honge", "hoshiyar", "hua", "hui", "hukm", "imtihan", "inkaar", "insaan", "insaf",
        "intezar", "izzat", "ja", "jaag", "jaan", "jal", "jalna", "jama", "jamna", "janwar", "jao", "jhoot",
        "jhooti", "jism", "jitna", "jitni", "jiya", "jiyo", "jodi", "joota", "jootay", "josh", "juda",
        "jura", "jurat", "ka", "kabhi", "kach", "kaisay", "kalma", "kam", "kan", "kanp", "kapra", "kara",
        "karobar", "karta", "karti", "kasam", "kasoor", "kat", "katna", "kay", "ke", "keh", "kehna",
        "khabar", "khali", "khan", "khao", "khane", "khara", "khareed", "khat", "khatam", "khatra",
        "khayal", "khil", "khiladi", "khilana", "khirki", "khoya", "khud", "khula", "khwab", "khwaha",
        "kia", "kisi", "kitab", "kitne", "kitni", "kiya", "kiyon", "ko", "koi", "kon", "koon", "koshish",
        "kuch", "kuchh", "kyu", "la", "laga", "lagao", "lagay", "laik", "laikin", "lakin", "lal", "lane",
        "larka", "larki", "larnay", "lene", "log", "loo", "lout", "maan", "lo", "maang", "mablag", "madad",
        "mag", "mahol", "maja", "majboor", "majha", "makaan", "makhlooq", "mal", "malik", "man", "mana",
        "mangoo", "manna", "mar", "marna", "masla", "masroof", "mat", "matlab", "maut", "mazdoor",
        "mazedar", "meherbani", "mein", "mehfooz", "mehmaan", "mian", "mil", "mila", "milna", "minnat",
        "mirchi", "misal", "misaal", "mitna", "momin", "muft", "muh", "muhabbat", "mukammal", "mumkin",
        "munasib", "muntazir", "murda", "musalman", "musibat", "mustaqil", "mutabiq", "naak", "naam",
        "naayab", "nafa", "naha", "nahin", "nakam", "nakal", "namaz", "namkeen", "namumkin", "nanha",
        "naqal", "naqsha", "naraz", "nas", "nasib", "nau", "nazar", "nazdeek", "neend", "neela", "nikal",
        "nikla", "niklo", "nisf", "nishan", "nok", "nokar", "number", "nyaaz", "oon", "ooper", "oth", "pak",
        "pakao", "pal", "palat", "papita", "par", "para", "parh", "parhai", "parho", "parna", "pas",
        "pasand", "pasina", "pata", "pathar", "patla", "patli", "qabool", "qadam", "qadmon", "qaidi",
        "qalam", "qanoon", "qareeb", "qasam", "qatal", "qeemat", "qeemti", "qism", "qissa", "qiyaam",
        "qiyas", "raah", "rab", "rafiq", "raghib", "raho", "raja", "raj", "rakh", "rakha", "rakho", "rakna",
        "rasta", "razai", "riha", "rihai", "rizq", "rok", "rona", "ruko", "ruppay", "sa", "saaf", "saans",
        "saaqi", "sab", "sabab", "sabak", "sabha", "sach", "sachai", "sadqa", "safar", "sahi", "sahil",
        "saktay", "saleeqa", "samajh", "sambhal", "sambhalo", "samna", "sanp", "sard", "sardiyan", "sardi",
        "sath", "sawal", "saza", "se", "sehmat", "sekh", "sekhna", "shab", "shagird", "shak", "shakal",
        "shamil", "shan", "sharam", "shart", "sher", "shehar", "shikwa", "shikayat", "shisha", "shor",
        "shukr", "shuru", "sifarish", "sigrat", "sindh", "sirf", "sitam", "siwa", "socha", "soorat",
        "sitaray", "subha", "suraj", "surat", "ta", "taaza", "tab", "tabiyat", "tafseel", "tahaqeeq", "tak",
        "takleef", "talab", "tamanna", "tamashai", "taraf", "tarah", "tariqa", "tark", "tarteeb", "tawajjo",
        "taza", "teekha", "teekhi", "tees", "thak", "thakan", "thali", "thek", "thori", "thora", "tifi",
        "tijarat", "tik", "tikana", "til", "tilak", "tital", "timatar", "tin", "titar", "to", "tofaan",
        "tujhe", "tujh", "tuk", "tukde", "tumhara", "tumhari", "uth", "utha", "utho", "utar", "utarna",
        "vaada", "waada", "wafa", "wah", "wahin", "waisa", "waise", "wajan", "wakil", "wala", "wali",
        "walay", "wapas", "warid", "wasi", "wasool", "watan", "wazir", "wazeh", "weham", "wohi", "ya",
        "yaad", "yaar", "yahan", "yahi", "yakeen", "yani", "ye", "yehi", "yun", "zaban", "zada", "zameen",
        "zamana", "zanjeer", "zati", "ziada", "zindagi", "zor",),
    Lang.URDU to listOf("امی","ابو","بہن","بیٹا","بیٹی","بابا","ماما","چچا","صبح","شام","رات","دن","ہفتہ","مہینہ","سال","وقت","دیر","جلدی","کھانا","پانی","چائے","روٹی","سالن","چاول","گوشت","سبزی","پھل","دودھ","اسکول","کالج","دفتر","بازار","شہر","گاؤں","محلہ","گلی","سڑک","موبائل","فون","پیغام","تصویر","ویڈیو","انٹرنیٹ","کمپیوٹر","برا","بڑا","چھوٹا","نیا","پرانا","گرم","ٹھنڈا","مشکل","آسان","خوش","اداس","تھکا","بیمار","آنا","جانا","پینا","سونا","اٹھنا","بیٹھنا","چلنا","دوڑنا","لکھنا","پڑھنا","سننا","بولنا","دیکھنا","سمجھنا","سوچنا","چاہنا","دینا","لینا","مبارک","سالگرہ","خوشی","غم","محبت","دوستی","رشتہ","شادی","بچہ","پیسہ","روپے","مہنگا","سستا","قیمت","دکان","چیز","سامان","کپڑے","کتاب","قلم","کاغذ"),
    Lang.AR to listOf("مرحبا","كيف","أنت","هذا","هذه","نعم","لا","شكرا","من","فضلك","صباح","مساء","ليل","يوم","اليوم","غدا","أمس","بيت","عمل","مدرسة","صديق","أخ","أخت","أم","أب","ماء","طعام","شاي","قهوة","كتاب","هاتف","رسالة","سلام","خير","كثير","قليل","جيد","جميل","كبير","صغير","سعيد","حزين","أحب","أريد","أعرف","أذهب","أفعل","متى","أين","كيف","لماذا","ماذا","هو","هي","نحن","هم","أنتم","أنا","كل","شيء","وقت","طريق","مدينة","بلد","لغة","كلمة"),
    Lang.HI to listOf("है","हैं","क्या","और","मेरा","मेरी","तुम","आप","हम","यह","वह","नहीं","अच्छा","ठीक","कल","आज","अभी","भाई","दोस्त","घर","काम","बात","नमस्ते","धन्यवाद","कृपया","हाँ","ना","बहुत","थोड़ा","ज़्यादा","पहले","बाद","फिर","लेकिन","अगर","भी","करना","करो","हो","होगा","था","थी","गया","आया","रहा","रही","चाहिए","सकता","सकती","कैसे","कहाँ","कब","क्यों","कितना","पानी","खाना","चाय","स्कूल","फ़ोन","संदेश","समय","दिन","रात","सुबह","शाम","प्यार","खुशी","दिल","ज़िंदगी","दुनिया","लोग","किताब","पैसा","बाज़ार","शहर","गाँव"),
    Lang.PS to listOf("ښه","بد","هو","ده","زه","ته","موږ","تاسو","هغه","دا","دی","نه","څنګه","ولې","چېرته","کله","څه","څوک","او","خو","بیا","نن","سبا","پرون","سهار","ماښام","شپه","ورځ","کور","کار","ښوونځی","ملګری","ورور","خور","مور","پلار","اوبه","ډوډۍ","چای","کتاب","تلیفون","پیغام","سلام","مننه","مهرباني","سم","ډېر","لږ","لوی","کوچنی","خوشحال","غمجن","ښکلی","ژوند","نړۍ","خلک","وخت","لار","ښار","کلی"),
    Lang.PA to listOf("ہے","ہن","کی","تے","میرا","میری","تُساں","میں","اوہ","ایہ","نہیں","چنگا","ٹھیک","کل","اج","ہنے","ویر","دوست","گھر","کم","گل","سلام","شکریہ","مہربانی","ہاں","نہ","بہت","تھوڑا","زیادہ","پہلاں","بعد","فیر","پر","جے","وی","کرنا","کرو","ہو","ہووے","سی","گئیا","آیا","رہا","چاہیدا","سکدا","کیویں","کِتھے","کدوں","کیوں","کِنّا","پانی","کھانا","چاہ","سکول","فون","پیغام","ویلا","دن","رات","سویر","شام","پیار","خوشی","دل","زندگی","دنیا","لوک","کتاب","پیسہ","بازار","شہر","پنڈ"),
    Lang.DE to listOf("der","die","das","und","ist","nicht","ich","du","wir","sie","es","ein","eine","mit","für","auf","von","zu","den","dem","sich","auch","aber","wie","was","wer","wo","wann","warum","weil","noch","schon","sehr","mehr","kann","muss","will","haben","sein","werden","geht","gut","schlecht","danke","bitte","hallo","ja","nein","heute","morgen","gestern","haus","arbeit","schule","freund","bruder","schwester","mutter","vater","wasser","essen","tee","kaffee","buch","telefon","nachricht","zeit","tag","nacht","abend","liebe","glück","leben","welt","leute","stadt","land","straße","geld","markt","schön","groß","klein","neu","alt","schnell","langsam"),
    Lang.ZH to listOf("的","我","你","他","她","我们","你们","他们","是","不","有","在","了","这","那","和","就","也","都","很","好","谢谢","请","你好","早安","晚上好","今天","明天","昨天","现在","家","工作","学校","朋友","兄弟","姐妹","妈妈","爸爸","水","饭","茶","咖啡","书","手机","信息","时间","白天","晚上","早上","爱","开心","生活","世界","人","城市","国家","钱","市场","漂亮","大","小","新","旧","快","慢"),
    Lang.FR to listOf("le","la","les","et","est","ne","pas","je","tu","nous","vous","ils","un","une","de","du","des","pour","avec","sur","dans","que","qui","quoi","où","quand","pourquoi","parce","encore","déjà","très","plus","peut","doit","veut","avoir","être","aller","bien","merci","plaît","bonjour","oui","non","aujourd'hui","demain","hier","maison","travail","école","ami","frère","sœur","mère","père","eau","nourriture","thé","café","livre","téléphone","message","temps","jour","nuit","matin","soir","amour","bonheur","vie","monde","gens","ville","pays","rue","argent","marché","beau","grand","petit","nouveau","vieux","vite","lentement"),
    Lang.ES to listOf("el","la","los","las","y","es","no","yo","tú","nosotros","ellos","un","una","de","del","para","con","sobre","en","que","quién","qué","dónde","cuándo","porque","todavía","ya","muy","más","puede","debe","quiere","tener","ser","ir","bien","gracias","favor","hola","sí","hoy","mañana","ayer","casa","trabajo","escuela","amigo","hermano","hermana","madre","padre","agua","comida","té","café","libro","teléfono","mensaje","tiempo","día","noche","tarde","amor","felicidad","vida","mundo","gente","ciudad","país","calle","dinero","mercado","bonito","grande","pequeño","nuevo","viejo","rápido","lento")
)

private val emojiKeywords = mapOf(
    "😀" to "smile khush happy grin", "😂" to "hansi laugh funny lol",
    "🥰" to "pyar love cute", "😍" to "love pyar dil eyes",
    "😎" to "cool style chashma", "🤔" to "soch think hmm",
    "😢" to "rona sad aansu dukh", "😡" to "gussa angry naraz",
    "👍" to "acha ok like thumbs", "👏" to "taali clap shabash",
    "🙏" to "dua please shukriya namaste", "❤️" to "dil love heart pyar",
    "🔥" to "aag fire hot", "🎉" to "party mubarak celebration",
    "✨" to "chamak sparkle magic", "💯" to "sau hundred perfect",
    "😴" to "neend sleep sona", "🤲" to "dua haath prayer",
    "🫶" to "dil haath love", "👌" to "ok perfect theek",
    "✌️" to "jeet victory peace", "🤝" to "haath milana deal dost",
    "💪" to "taqat strong muscle", "🙌" to "haath upar khushi",
    "🌙" to "chand moon raat", "⭐" to "sitara star",
    "☀️" to "sooraj sun din", "🌧️" to "barish rain",
    "🍵" to "chai tea", "🍔" to "burger khana",
    "🍕" to "pizza khana", "🎂" to "cake salgirah birthday",
    "⚽" to "football ball", "🏏" to "cricket bat",
    "🚗" to "car gari", "✈️" to "jahaz plane safar",
    "🏠" to "ghar home", "📱" to "mobile phone",
    "💻" to "laptop computer", "📚" to "kitab book parhai"
)

private val autocorrect = mapOf(
    "teh" to "the", "recieve" to "receive", "adress" to "address",
    "seperate" to "separate", "occured" to "occurred", "definately" to "definitely",
    "goverment" to "government", "enviroment" to "environment",
    "accomodate" to "accommodate", "tommorow" to "tomorrow",
    "kal" to "kal", "mujy" to "mujhe", "mujhy" to "mujhe",
    "nhi" to "nahi", "kr" to "kar", "kro" to "karo",
    "bht" to "bohat", "boht" to "bohat", "acha" to "acha",
    "thek" to "theek", "thk" to "theek", "ap" to "aap",
    "tomorow" to "tomorrow", "recive" to "receive", "addres" to "address",
    "seperat" to "separate", "definatly" to "definitely", "occurd" to "occurred",
    "governmnet" to "government", "enviornment" to "environment",
    "accomodation" to "accommodation", "muje" to "mujhe", "mujhae" to "mujhe",
    "nhe" to "nahi", "nhi" to "nahi", "thik" to "theek", "bhut" to "bohat",
    "mein" to "mein", "hai" to "hai", "hain" to "hain"
).filter { it.key != it.value }

private val urduQuestionWords = setOf(
    "kya", "kyun", "kyu", "kaise", "kaisay", "kahan", "kab", "kidhar",
    "کیا", "کیوں", "کیسے", "کہاں", "کب"
)

private fun withEndingPunctuation(input: String): String {
    val text = input.trim()
    if (text.isEmpty()) return text
    if (text.last() in ".?!,\u06D4\u061F") return text
    val words = text.lowercase()
        .split(Regex("[^a-z\\u0600-\\u06FF]+"))
        .filter { it.isNotEmpty() }
    val isQuestion = words.takeLast(3).any { it in urduQuestionWords }
    return text + if (isQuestion) "?" else "."
}

private val romanMarkers = listOf(
    "hai", "hain", "kya", "aur", "mera", "tum", "aap", "nahi",
    "bhai", "kal", "aaj", "abhi", "kaam", "baat", "shukriya",
    "theek", "acha", "kyun", "kahan", "kaise", "bohat", "chahiye"
)

private val sentenceTerminators = setOf('.', '!', '?', '۔', '؟')

@Composable
fun KeyboardScreen(bridge: KeyboardInputBridge, sensitive: Boolean, settingsVersion: Int = 0) {
    val context0 = LocalContext.current
    val prefs = remember(settingsVersion) {
        context0.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
    }
    P = when (prefs.getString("flutter.theme", "dark")) {
        "emerald" -> EmeraldPalette
        "neon" -> NeonPalette
        else -> DarkPalette
    }
    VibrationOn = prefs.getBoolean("flutter.vibration", true)
    val suggestionsOn = prefs.getBoolean("flutter.suggestions", true)
    var lang by remember(settingsVersion) {
        mutableStateOf(
            when (prefs.getString("flutter.default_lang", "en")) {
                "roman" -> Lang.ROMAN
                "urdu" -> Lang.URDU
                "ar" -> Lang.AR
                "hi" -> Lang.HI
                "ps" -> Lang.PS
                "pa" -> Lang.PA
                "de" -> Lang.DE
                "zh" -> Lang.ZH
                "fr" -> Lang.FR
                "es" -> Lang.ES
                else -> Lang.EN
            }
        )
    }
    var currentWord by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(Mode.LETTERS) }
    var shift by remember { mutableStateOf(ShiftState.OFF) }
    var lastShiftTap by remember { mutableLongStateOf(0L) }
    val context = LocalContext.current
    var targetLang by remember(settingsVersion) {
        mutableStateOf(prefs.getString("flutter.target_lang", "en") ?: "en")
    }
    var aiSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var sentenceEndPending by remember { mutableStateOf(false) }
    var sentenceEndFired by remember { mutableStateOf(false) }
    var aiSuggestInFlight by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun fireAiSentenceSuggestions(sentence: String) {
        if (aiSuggestInFlight) return
        if (sensitive || !suggestionsOn) return
        val key = prefs.getString("flutter.gemini_key", "") ?: ""
        val todayS = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val countS = if (prefs.getString("flutter.ai_date", "") == todayS)
            prefs.getLong("flutter.ai_count", 0L) else 0L
        if (countS >= 50) return
        val langName = when (lang) {
            Lang.ROMAN -> "Roman Urdu (English letters). Roman Urdu is NOT Hindi."
            Lang.URDU -> "Urdu script (Pakistani Urdu). Do NOT use Hindi/Devanagari."
            Lang.EN -> "English"
            Lang.AR -> "Arabic"
            Lang.HI -> "Hindi (Devanagari)"
            Lang.PS -> "Pashto"
            Lang.PA -> "Punjabi (Shahmukhi)"
            Lang.DE -> "German"
            Lang.ZH -> "Chinese"
            Lang.FR -> "French"
            Lang.ES -> "Spanish"
        }
        val prompt = "You are the suggestion engine of a Pakistani keyboard. " +
            "The user just finished this sentence in $langName: \"$sentence\". " +
            "Give exactly 3 short next-sentence starter suggestions (2 to 4 words each), " +
            "in the same language and script, most likely first. " +
            "Reply with ONLY the 3 phrases, one per line, no numbers, nothing else."
        aiSuggestInFlight = true
        scope.launch {
            try {
                AiClient.ask(key, prompt).onSuccess { reply ->
                    prefs.edit()
                        .putString("flutter.ai_date", todayS)
                        .putLong("flutter.ai_count", countS + 1)
                        .apply()
                    aiSuggestions = reply.lines()
                        .map { it.trim().trim('.', ',', '1', '2', '3', ')', '-') }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .take(3)
                }
            } finally {
                aiSuggestInFlight = false
            }
        }
    }
    var aiTitle by remember { mutableStateOf("") }
    var aiResult by remember { mutableStateOf("") }
    var aiOriginal by remember { mutableStateOf("") }
    var aiKind by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    var tone by remember(settingsVersion) {
        mutableStateOf(prefs.getString("flutter.tone", "friendly") ?: "friendly")
    }
    var lastInserted by remember { mutableStateOf("") }
    var lastOriginal by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsSpeed by remember { mutableStateOf(prefs.getFloat("flutter.tts_speed", 1.0f)) }
    var ttsVoiceName by remember {
        mutableStateOf(prefs.getString("flutter.tts_voice", "") ?: "")
    }
    var clips by remember { mutableStateOf<List<String>>(emptyList()) }
    var emojiQuery by remember { mutableStateOf("") }
    var swipeMode by remember { mutableStateOf(false) }
    var swipeLetters by remember { mutableStateOf("") }
    var swipePath by remember { mutableStateOf<List<Offset>>(emptyList()) }

    fun finishSwipe() {
        val raw = swipeLetters
        swipeLetters = ""
        if (raw.length < 3) return
        val list = (wordlists[lang] ?: emptyList()) + (extraWords[lang] ?: emptyList())
        fun isSubsequence(word: String, path: String): Boolean {
            var i = 0
            var skippedDouble = false
            for (c in path) {
                if (i < word.length && word[i] == c) {
                    i++
                    // One repeated letter in the word may be skipped
                    if (i < word.length && word[i] == word[i - 1] && !skippedDouble) {
                        i++
                        skippedDouble = true
                    }
                }
            }
            if (!skippedDouble && i == word.length - 1 && i > 0 &&
                word[i] == word[i - 1]) i++
            return i == word.length
        }
        val best = list.filter {
            it.length >= 2 && it.first() == raw.first() && it.last() == raw.last() &&
                isSubsequence(it, raw)
        }.minByOrNull { kotlin.math.abs(it.length - raw.length) + (raw.length - it.length) }
        bridge.commit((best ?: raw) + " ")
        currentWord = ""
    }

    fun loadClips() {
        val saved = (prefs.getString("flutter.clips", "") ?: "")
            .split("\u0001").filter { it.isNotBlank() }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val current = cm.primaryClip?.getItemAt(0)?.coerceToText(context)
            ?.toString()?.trim().orEmpty()
        val all = if (current.isNotEmpty() && !sensitive)
            (listOf(current) + saved).distinct().take(10) else saved
        clips = all
        prefs.edit().putString("flutter.clips", all.joinToString("\u0001")).apply()
    }

    fun withEngine(onReady: (TextToSpeech) -> Unit) {
        val existing = tts
        if (existing != null) {
            onReady(existing)
            return
        }
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts = engine
                onReady(engine)
            } else {
                speaking = false
                Toast.makeText(context, "Awaz wala system nahi mila",
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    var urduVoiceToastShown by remember { mutableStateOf(false) }

    fun urduVoices(engine: TextToSpeech) =
        engine.voices?.filter { it.locale.language.equals("ur", true) }
            ?.sortedWith(compareByDescending<Voice> { it.locale.country.equals("PK", true) }
                .thenByDescending { it.quality >= Voice.QUALITY_HIGH }
                .thenByDescending { it.quality }
                .thenByDescending { it.isNetworkConnectionRequired }
                .thenBy { it.name }) ?: emptyList()

    fun hasUrduScript(text: String): Boolean =
        text.any { c ->
            val cp = c.code
            cp in 0x0600..0x06FF || cp in 0x0750..0x077F ||
                cp in 0xFB50..0xFDFF || cp in 0xFE70..0xFEFF
        }

    fun looksLikeRomanUrdu(text: String): Boolean {
        val tokens = text.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return false
        val romanSet = romanMarkers.toSet() +
            (wordlists[Lang.ROMAN] ?: emptyList()) +
            (extraWords[Lang.ROMAN] ?: emptyList())
        val engSet = (wordlists[Lang.EN] ?: emptyList()).toSet() +
            (extraWords[Lang.EN] ?: emptyList())
        val romanHits = tokens.count { it in romanSet }
        val engHits = tokens.count { it in engSet }
        return romanHits > 0 && romanHits >= engHits
    }

    fun speakWith(engine: TextToSpeech, text: String, urdu: Boolean) {
        val locale = if (urdu) Locale("ur", "PK") else Locale.US
        var ok = true
        if (urdu) {
            val available = engine.isLanguageAvailable(locale)
            val missing = available == TextToSpeech.LANG_MISSING_DATA ||
                available == TextToSpeech.LANG_NOT_SUPPORTED
            if (missing && !urduVoiceToastShown) {
                urduVoiceToastShown = true
                Toast.makeText(context,
                    "Urdu voice download karo: Settings > Text-to-speech",
                    Toast.LENGTH_LONG).show()
            }
            val voices = urduVoices(engine)
            Log.i("SunoTTS", "ur-PK available=$available urVoices=" +
                voices.joinToString { "${it.name}|${it.locale}|q=${it.quality}|net=${it.isNetworkConnectionRequired}" })
            val chosen = voices.firstOrNull { it.name == ttsVoiceName }
                ?: voices.firstOrNull { it.locale.country.equals("PK", true) && it.quality >= Voice.QUALITY_HIGH }
                ?: voices.firstOrNull { it.locale.country.equals("PK", true) }
                ?: voices.firstOrNull { it.quality >= Voice.QUALITY_HIGH }
                ?: voices.firstOrNull()
            if (chosen != null) {
                try { engine.language = chosen.locale } catch (_: Exception) {}
                try { engine.voice = chosen } catch (_: Exception) {}
            } else {
                val res = engine.setLanguage(if (missing) Locale.US else locale)
                if (res == TextToSpeech.LANG_MISSING_DATA ||
                    res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    try { engine.setLanguage(Locale.getDefault()) } catch (_: Exception) {}
                }
            }
            engine.setSpeechRate(0.92f * ttsSpeed)
            engine.setPitch(1.0f)
            Log.i("SunoTTS", "Urdu speak: locale=${engine.voice?.locale ?: locale} " +
                "voice=${engine.voice?.name} quality=${engine.voice?.quality} " +
                "rate=${0.92f * ttsSpeed} pitch=1.0")
        } else {
            val res = engine.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA ||
                res == TextToSpeech.LANG_NOT_SUPPORTED) {
                Toast.makeText(context, "English voice phone mein nahi hai",
                    Toast.LENGTH_SHORT).show()
                ok = false
            }
            engine.setSpeechRate(1.0f * ttsSpeed)
            engine.setPitch(1.0f)
            Log.i("SunoTTS", "English speak: locale=${engine.voice?.locale ?: locale} " +
                "voice=${engine.voice?.name} rate=${1.0f * ttsSpeed} pitch=1.0")
        }
        if (!ok) {
            speaking = false
            return
        }
        engine.setOnUtteranceProgressListener(
            object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { speaking = false }
                @Deprecated("deprecated")
                override fun onError(id: String?) { speaking = false }
            })
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "read-aloud")
    }

    fun readAloud() {
        if (sensitive) {
            Toast.makeText(context, "Password field — Suno band hai",
                Toast.LENGTH_SHORT).show()
            return
        }
        if (speaking) {
            tts?.stop()
            speaking = false
            Log.i("SunoTTS", "Stopped by Suno tap")
            return
        }
        val text = bridge.textBeforeCursor().trim()
        if (text.isEmpty()) {
            Toast.makeText(context, "Pehle kuch likho, phir 🔊 dabao",
                Toast.LENGTH_SHORT).show()
            return
        }
        val urduScript = hasUrduScript(text)
        val romanUrdu = !urduScript && looksLikeRomanUrdu(text)
        if (romanUrdu) {
            val key = prefs.getString("flutter.gemini_key", "") ?: ""
            speaking = true
            Toast.makeText(context, "Roman Urdu → Urdu script ban raha hai…",
                Toast.LENGTH_SHORT).show()
            scope.launch {
                val prompt = "Convert this Roman Urdu text to Urdu script only. " +
                    "Return only the Urdu script, no explanation, no Roman letters: $text"
                val reply = try {
                    withTimeoutOrNull(8000L) { AiClient.ask(key, prompt) }
                } catch (e: Exception) {
                    null
                }
                if (!speaking) return@launch
                val raw = reply?.getOrNull()?.trim()
                    ?.replace("```", "")?.trim()
                    ?.trim('"', '\'', '`')
                val converted = raw?.takeIf { it.isNotEmpty() && hasUrduScript(it) }
                if (converted != null) {
                    Log.i("SunoTTS", "Roman → Urdu script: $converted")
                    Toast.makeText(context, "Urdu: $converted",
                        Toast.LENGTH_LONG).show()
                } else {
                    Log.i("SunoTTS", "Conversion failed — speaking original Roman text")
                    Toast.makeText(context,
                        "Conversion nahi hui — asal text bol raha hun",
                        Toast.LENGTH_SHORT).show()
                }
                val toSpeak = converted ?: text
                withEngine { engine ->
                    if (speaking) {
                        Log.i("SunoTTS", "Roman→Urdu speak text=$toSpeak")
                        speakWith(engine, toSpeak, true)
                    }
                }
            }
            return
        }
        speaking = true
        withEngine { engine ->
            if (speaking) {
                Log.i("SunoTTS", "Direct speak urdu=$urduScript text=$text")
                speakWith(engine, text, urduScript)
            }
        }
    }

    fun cycleSunoLongPress() {
        val speeds = listOf(0.8f, 1.0f, 1.25f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - ttsSpeed) < 0.01f }
        val next = speeds[(idx + 1) % speeds.size]
        ttsSpeed = next
        prefs.edit().putFloat("flutter.tts_speed", next).apply()
        tts?.setSpeechRate(next)
        Toast.makeText(context, "Suno speed: ${next}x", Toast.LENGTH_SHORT).show()
        if (lang == Lang.EN) return
        withEngine { engine ->
            val voices = urduVoices(engine)
            if (voices.size <= 1) {
                Toast.makeText(context, "Sirf ek Urdu awaz hai", Toast.LENGTH_SHORT).show()
            } else {
                val cur = voices.indexOfFirst { it.name == ttsVoiceName }
                val nextVoice = voices[(cur + 1) % voices.size]
                ttsVoiceName = nextVoice.name
                prefs.edit().putString("flutter.tts_voice", nextVoice.name).apply()
                try { engine.voice = nextVoice } catch (_: Exception) {}
                Toast.makeText(context, "Urdu awaz: ${nextVoice.name}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startVoice() {
        Toast.makeText(context, "🎤 Mic dab gaya, check kar raha hun…",
            Toast.LENGTH_SHORT).show()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context,
                "Pehle app khol kar Mic permission do", Toast.LENGTH_LONG).show()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(context,
                "Is phone par voice typing available nahi", Toast.LENGTH_LONG).show()
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                Toast.makeText(context, "🎤 Bolo, sun raha hun…", Toast.LENGTH_SHORT).show()
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Mic permission nahi mili — app se Allow karo"
                    SpeechRecognizer.ERROR_NO_MATCH ->
                        "Awaz samajh nahi ayi, qareeb se bolo"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Koi awaz nahi ayi, dobara bolo"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Internet chahiye voice typing ke liye"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                        "Mic busy hai, thodi dair baad try karo"
                    else -> "Voice error code: $error"
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                recognizer.destroy()
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    bridge.commit(withEndingPunctuation(text) + " ")
                    currentWord = ""
                }
                recognizer.destroy()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                if (lang == Lang.EN) "en-US" else "ur-PK")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        listening = true
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            listening = false
            Toast.makeText(context, "Mic shuru nahi hua: ${e.message}",
                Toast.LENGTH_LONG).show()
        }
    }

    // Copy hote hi clipboard history mein khud save
    DisposableEffect(sensitive) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            if (!sensitive) loadClips()
        }
        cm.addPrimaryClipChangedListener(listener)
        onDispose { cm.removePrimaryClipChangedListener(listener) }
    }

    fun runAi(kind: String) {
        val s = L10n[lang] ?: EnStrings
        val text = bridge.textBeforeCursor().trim()
        if (text.isEmpty()) {
            Toast.makeText(context, "Pehle kuch likho, phir AI dabao", Toast.LENGTH_SHORT).show()
            return
        }
        val key = prefs.getString("flutter.gemini_key", "") ?: ""
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val count = if (prefs.getString("flutter.ai_date", "") == today)
            prefs.getLong("flutter.ai_count", 0L) else 0L
        if (count >= 50) {
            Toast.makeText(context, "Aaj ki 50 free AI limit khatam", Toast.LENGTH_LONG).show()
            return
        }
        val toneText = when (tone) {
            "professional" -> "Use a professional, respectful tone. "
            "formal" -> "Use a very formal tone. "
            else -> "Use a friendly, natural tone. "
        }
        val prompt = when (kind) {
            "translate" -> {
                val target = targetName(targetLang)
                "You are a translation engine for a Pakistani keyboard. " +
                    "Translate the text into $target. " +
                    "Roman Urdu is NOT Hindi. Keep names, numbers and emoji unchanged. " +
                    "If the text is already in the target language, return it improved slightly. " +
                    toneText + "Reply with ONLY the translation, nothing else.\n\nText: $text"
            }
            "improve" -> "Improve this text: fix grammar and spelling, make it clear " +
                "and natural, keep the same language and script (Roman Urdu stays Roman " +
                "Urdu, Urdu stays Urdu script, English stays English). Keep the meaning. " +
                toneText + "Reply with ONLY the improved text, nothing else.\n\nText: $text"
            "expand" -> "Is text ko tafseel se lamba karo, matlab wahi rakho, " +
                "zaban wahi rakho jo text ki hai. Sirf naya text do:\n$text"
            "shorten" -> "Is text ko chhota karo, matlab wahi rakho, zaban " +
                "wahi rakho. Sirf naya text do:\n$text"
            "summarize" -> "Is text ka khulasa 1-2 jumlon mein do, zaban wahi " +
                "rakho. Sirf khulasa do:\n$text"
            else -> {
                val target = targetShortName(targetLang)
                "Write 3 short, natural replies to this message in $target. " +
                    "Roman Urdu is NOT Hindi. " +
                    toneText + "Number them 1. 2. 3. each on its own line, nothing else.\n\nMessage: $text"
            }
        }
        aiKind = kind
        aiOriginal = text
        aiTitle = when (kind) {
            "translate" -> s.translate
            "improve" -> s.improve
            "expand" -> s.expand
            "shorten" -> s.shorten
            "summarize" -> s.summarize
            else -> s.reply
        }
        aiResult = ""
        aiLoading = true
        scope.launch {
            val result = AiClient.ask(key, prompt)
            aiLoading = false
            result.onSuccess {
                aiResult = it
                prefs.edit()
                    .putString("flutter.ai_date", today)
                    .putLong("flutter.ai_count", count + 1)
                    .apply()
            }.onFailure {
                aiResult = "⚠️ " + (it.message ?: "AI se jawab nahi aya")
            }
        }
    }

    fun toastPhase2() {
        Toast.makeText(context, "Phase 2 mein aayega", Toast.LENGTH_SHORT).show()
    }

    fun cycleLang(direction: Int) {
        val order = Lang.entries.toList()
        val index = order.indexOf(lang)
        lang = order[(index + direction + order.size) % order.size]
        mode = Mode.LETTERS
        shift = ShiftState.OFF
        currentWord = ""
        aiSuggestions = emptyList()
        aiTitle = ""
        sentenceEndPending = false
        prefs.edit().putString("flutter.default_lang", lang.name.lowercase()).apply()
        Toast.makeText(context, lang.label, Toast.LENGTH_SHORT).show()
    }

    fun onKey(act: Act) {
        when (act) {
            is Act.Char -> {
                var text = act.text
                val isTerm = text.length == 1 && text[0] in sentenceTerminators
                if (isTerm) {
                    sentenceEndPending = true
                    sentenceEndFired = false
                    aiSuggestions = emptyList()
                } else {
                    sentenceEndPending = false
                    if (text.length == 1 && (text[0].isLetter() || text[0].code > 127)
                        && currentWord.isEmpty() && aiSuggestions.isNotEmpty()) {
                        aiSuggestions = emptyList()
                    }
                }
                if (lang.latin && text.length == 1 && text[0].isLetter()) {
                    text = if (shift == ShiftState.OFF) text.lowercase() else text.uppercase()
                    if (shift == ShiftState.SHIFT) shift = ShiftState.OFF
                }
                bridge.commit(text)
                currentWord = if (text.length == 1 && (text[0].isLetter() || text[0].code > 127)) {
                    currentWord + text
                } else ""
            }
            Act.Shift -> {
                val now = System.currentTimeMillis()
                shift = when {
                    shift == ShiftState.CAPS -> ShiftState.OFF
                    shift == ShiftState.SHIFT && now - lastShiftTap < 400 -> ShiftState.CAPS
                    shift == ShiftState.SHIFT -> ShiftState.OFF
                    else -> ShiftState.SHIFT
                }
                lastShiftTap = now
            }
            Act.Backspace -> { bridge.delete(); currentWord = currentWord.dropLast(1); sentenceEndPending = false }
            Act.Symbols -> mode = Mode.SYMBOLS
            Act.Letters -> mode = Mode.LETTERS
            Act.Emoji -> mode = Mode.EMOJI
            Act.Globe -> cycleLang(1)
            Act.Space -> {
                // Sentence-end AI suggestion trigger
                val beforeSpace = bridge.textBeforeCursor()
                val trimmedSpace = beforeSpace.trimEnd()
                val lastChSpace = trimmedSpace.lastOrNull()
                val isTermEndSpace = sentenceEndPending && !sentenceEndFired &&
                    lastChSpace != null && lastChSpace in sentenceTerminators
                if (isTermEndSpace && !sensitive && suggestionsOn) {
                    val parts = trimmedSpace.split(Regex("[.!?۔؟]"))
                    val sentence = (parts.filter { it.isNotBlank() }.lastOrNull() ?: trimmedSpace).trim()
                    val wc = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }.size
                    if (wc >= 3) {
                        sentenceEndFired = true
                        fireAiSentenceSuggestions(sentence.trim().trimEnd('.', '!', '?', '۔', '؟'))
                    }
                }
                sentenceEndPending = false
                // Asal text se akhri lafz lo (currentWord par bharosa nahi)
                val lastWord = bridge.textBeforeCursor()
                    .split(Regex("[^A-Za-z]+")).lastOrNull { it.isNotEmpty() } ?: ""
                val corrected = autocorrect[lastWord.lowercase()]
                if (corrected != null && lastWord.isNotEmpty()) {
                    bridge.replaceWord(lastWord, corrected)
                    Toast.makeText(context, "$lastWord → $corrected",
                        Toast.LENGTH_SHORT).show()
                } else {
                    bridge.commit(" ")
                }
                // Layout changes only via the globe key (no automatic switching).
                currentWord = ""
            }
            Act.Enter -> {
                val beforeEnter = bridge.textBeforeCursor()
                val trimmedEnter = beforeEnter.trimEnd()
                val lastChEnter = trimmedEnter.lastOrNull()
                val isTermEndEnter = sentenceEndPending && !sentenceEndFired &&
                    lastChEnter != null && lastChEnter in sentenceTerminators
                if (isTermEndEnter && !sensitive && suggestionsOn) {
                    val parts = trimmedEnter.split(Regex("[.!?۔؟]"))
                    val sentence = (parts.filter { it.isNotBlank() }.lastOrNull() ?: trimmedEnter).trim()
                    val wc = sentence.split(Regex("\\s+")).filter { it.isNotBlank() }.size
                    if (wc >= 3) {
                        sentenceEndFired = true
                        fireAiSentenceSuggestions(sentence.trim().trimEnd('.', '!', '?', '۔', '؟'))
                    }
                }
                sentenceEndPending = false
                bridge.enter(); currentWord = ""
            }
            Act.Hide -> bridge.hide()
        }
    }

    // Tap handlers keep running across recompositions: call the latest ones
    KeyHandlers.onKey = { act -> onKey(act) }
    KeyHandlers.cycleLang = { dir -> cycleLang(dir) }
    KeyHandlers.version = settingsVersion

    val kbStrings = L10n[lang] ?: EnStrings
    val screenH = LocalConfiguration.current.screenHeightDp
    // AI panel body is bounded and scrolls inside, so the keyboard never grows
    // over the app text box.
    val panelBodyMax = (screenH * 0.17f).coerceIn(92f, 140f).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(P.bg)
    ) {
        val maxW = maxWidth
        val landscape = maxW > 600.dp
        val keyH: Dp = when {
            landscape -> 38.dp
            maxW < 340.dp -> 44.dp
            maxW > 480.dp -> 52.dp
            else -> 48.dp
        }
        val numberH: Dp = if (landscape) 26.dp else 30.dp
        val fontSize = if (maxW < 340.dp) 16.sp else 19.sp

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = Kb.PadH, vertical = Kb.PadV),
            verticalArrangement = Arrangement.spacedBy(Kb.Gap)
        ) {
            // AI result panel (card style, bounded height, scrolls inside)
            if (!sensitive && aiTitle.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(Kb.RadiusPanel),
                            ambientColor = P.shadow, spotColor = P.shadow)
                        .clip(RoundedCornerShape(Kb.RadiusPanel))
                        .background(Brush.verticalGradient(listOf(P.keyHi, P.keyLo)))
                        .border(1.dp, Emerald.copy(alpha = 0.35f),
                            RoundedCornerShape(Kb.RadiusPanel))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(aiTitle, color = Emerald, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f))
                        Chip(kbStrings.close, width = 92.dp) { aiTitle = "" }
                    }
                    HorizontalDivider(color = P.edge)
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(max = panelBodyMax)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    if (aiLoading) {
                        Text(kbStrings.thinking, color = P.text, fontSize = 14.sp)
                    } else if (aiKind == "replies" && aiResult.isNotEmpty() &&
                        !aiResult.startsWith("⚠️")) {
                        // Har reply alag card: jis par tap karo, sirf wahi lagega
                        val options = aiResult
                            .split(Regex("(?m)^\\s*[123][.)]\\s*"))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        Text(kbStrings.tapReply,
                            color = P.gray, fontSize = 12.sp)
                        options.forEach { option ->
                            Box(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(Kb.RadiusTile))
                                    .background(P.bg)
                                    .border(1.dp, P.edge, RoundedCornerShape(Kb.RadiusTile))
                                    .clickable {
                                        bridge.replaceBeforeCursor(aiOriginal, option)
                                        lastInserted = option
                                        lastOriginal = aiOriginal
                                        aiTitle = ""
                                        currentWord = ""
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(option, color = P.text, fontSize = 14.sp)
                            }
                        }
                        Chip(kbStrings.close, width = 110.dp) { aiTitle = "" }
                    } else {
                        Text(aiResult, color = P.text, fontSize = 14.sp)
                        if (aiResult.isNotEmpty() && !aiResult.startsWith("⚠️")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip(kbStrings.insert, primary = true, width = 110.dp) {
                                    bridge.replaceBeforeCursor(aiOriginal, aiResult)
                                    lastInserted = aiResult
                                    lastOriginal = aiOriginal
                                    aiTitle = ""
                                    currentWord = ""
                                }
                                Chip(kbStrings.close, width = 110.dp) { aiTitle = "" }
                            }
                        }
                    }
                    } // end scroll body
                    HorizontalDivider(color = P.edge)
                    // Jawab row (target language) — inside the card, 8dp gap
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(kbStrings.jawab, color = P.gray, fontSize = 11.sp, maxLines = 1)
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            targetOptions.forEach { (code, label) ->
                                SelectChip(label, targetLang == code, 82.dp) {
                                    targetLang = code
                                    prefs.edit().putString("flutter.target_lang", code).apply()
                                }
                            }
                        }
                    }
                    // Tone row — compact, inside the card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(kbStrings.tone, color = P.gray, fontSize = 11.sp, maxLines = 1)
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "friendly" to kbStrings.friendly,
                                "professional" to kbStrings.professional,
                                "formal" to kbStrings.formal
                            ).forEach { (code, label) ->
                                SelectChip(label, tone == code, 96.dp) {
                                    tone = code
                                    prefs.edit().putString("flutter.tone", code).apply()
                                    if (aiKind.isNotEmpty()) runAi(aiKind)
                                }
                            }
                        }
                    }
                }
            }
            // Toolbar (scrolls sideways, all chips same height, labels follow the keyboard language)
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!sensitive) {
                    if (lastOriginal.isNotEmpty()) {
                        Chip(kbStrings.restore) {
                            bridge.replaceBeforeCursor(lastInserted, lastOriginal)
                            lastOriginal = ""
                            lastInserted = ""
                            currentWord = ""
                        }
                    }
                    Chip(kbStrings.translate, primary = true) { runAi("translate") }
                    Chip(kbStrings.improve) { runAi("improve") }
                    Chip(kbStrings.expand) { runAi("expand") }
                    Chip(kbStrings.shorten) { runAi("shorten") }
                    Chip(kbStrings.summarize) { runAi("summarize") }
                    Chip(kbStrings.reply) { runAi("replies") }
                    Chip(if (listening) kbStrings.listening else kbStrings.mic) {
                        if (!listening) startVoice()
                    }
                    Chip(if (speaking) kbStrings.stop else kbStrings.suno,
                        onClick = { readAloud() },
                        onLongClick = { cycleSunoLongPress() })
                    Chip(if (swipeMode) kbStrings.swipeOn else kbStrings.swipe) {
                        swipeMode = !swipeMode
                        if (swipeMode) Toast.makeText(context,
                            "Swipe mode ON — letters par ungli ghaseeto",
                            Toast.LENGTH_SHORT).show()
                    }
                    Chip(kbStrings.edit) {
                        mode = if (mode == Mode.EDIT) Mode.LETTERS else Mode.EDIT
                    }
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (mode == Mode.CLIPBOARD) Brush.verticalGradient(listOf(EmeraldHi, Emerald))
                            else Brush.verticalGradient(listOf(P.keyHi, P.keyLo))
                        )
                        .border(
                            1.dp,
                            if (mode == Mode.CLIPBOARD) EmeraldLo.copy(alpha = 0.5f) else P.edge,
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            loadClips()
                            mode = if (mode == Mode.CLIPBOARD) Mode.LETTERS
                                else Mode.CLIPBOARD
                        }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📋", fontSize = 14.sp)
                }
                Spacer(Modifier.width(2.dp))
            }

            // Suggestion strip: 3 different words, never the word already typed
            if (suggestionsOn && !sensitive && mode == Mode.LETTERS) {
                val localFound = suggestWords(lang, currentWord)
                val found = if (aiSuggestions.isNotEmpty()) {
                    val aiList = aiSuggestions
                        .filter { it.isNotBlank() && !it.equals(currentWord, true) }
                        .distinctBy { it.lowercase() }
                        .take(3)
                    (aiList + localFound).distinctBy { it.lowercase() }.take(3)
                } else localFound
                Row(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
                ) {
                    found.forEach { word ->
                        Box(
                            modifier = Modifier.weight(1f).height(32.dp)
                                .clip(RoundedCornerShape(Kb.RadiusKey))
                                .background(P.key.copy(alpha = 0.55f))
                                .border(1.dp, Emerald.copy(alpha = 0.18f),
                                    RoundedCornerShape(Kb.RadiusKey))
                                .clickable {
                                    bridge.replaceWord(currentWord, word)
                                    currentWord = ""
                                    aiSuggestions = emptyList()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(word, color = Emerald, fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(3 - found.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // Number row (emoji/clipboard/edit mein nahi)
            if (mode == Mode.LETTERS || mode == Mode.SYMBOLS) KeyRow(
                keys = (1..9).map { KeySpec(it.toString(), Act.Char(it.toString())) } +
                    KeySpec("0", Act.Char("0")),
                height = numberH, fontSize = 16.sp, shift = shift, onKey = ::onKey, bridge = bridge
            )

            when (mode) {
                Mode.LETTERS -> {
                    val scriptRows = scriptRowsFor(lang)
                    if (scriptRows != null) {
                        ScriptRows(scriptRows, keyH, fontSize, shift, ::onKey, bridge)
                    } else if (swipeMode) {
                        Box {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(Kb.Gap)
                            ) {
                                EnglishRows(keyH, fontSize, shift, ::onKey, bridge)
                            }
                            Box(
                                modifier = Modifier.matchParentSize()
                                    .pointerInput(lang) {
                                        val gap = Kb.Gap.toPx()
                                        val w = size.width
                                        val rowH =
                                            (size.height - 2f * gap) / 3f
                                        val rows = listOf(
                                            "qwertyuiop", "asdfghjkl", "zxcvbnm")
                                        fun rowAt(y: Float): Int =
                                            ((y + gap / 2f) /
                                                (rowH + gap)).toInt()
                                                .coerceIn(0, 2)
                                        fun unitOf(row: Int): Float {
                                            val gaps = when (row) {
                                                0 -> 9; 1 -> 10; else -> 8
                                            }
                                            return (w - gaps * gap) / 10f
                                        }
                                        fun letterAt(x: Float, y: Float): Char? {
                                            val row = rowAt(y)
                                            val letters = rows[row]
                                            val unit = unitOf(row)
                                            val leftBase = when (row) {
                                                1 -> 0.5f * unit + gap
                                                2 -> 1.5f * unit + gap
                                                else -> 0f
                                            }
                                            val col = ((x - leftBase) /
                                                (unit + gap)).toInt()
                                            val inKey = (x - leftBase) -
                                                col * (unit + gap) <= unit
                                            if (col < 0 ||
                                                col >= letters.length ||
                                                !inKey) return null
                                            return letters[col]
                                        }
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var dragging = false
                                            var path = ""
                                            val px = down.position.x
                                            val py = down.position.y
                                            val row = rowAt(py)
                                            val u2 = unitOf(2)
                                            swipePath = listOf(down.position)
                                            if (row == 2 && px > w - 1.5f * u2) {
                                                // Backspace: delete once, then hold-repeat
                                                KeyHandlers.onKey(Act.Backspace)
                                                val holdJob = scope.launch {
                                                    delay(400)
                                                    while (isActive) {
                                                        KeyHandlers.onKey(Act.Backspace)
                                                        delay(60)
                                                    }
                                                }
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes
                                                        .firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) break
                                                }
                                                holdJob.cancel()
                                                swipePath = emptyList()
                                                return@awaitEachGesture
                                            }
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes
                                                    .firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                if (!dragging &&
                                                    (change.position - down.position)
                                                        .getDistance() >
                                                    viewConfiguration.touchSlop) {
                                                    dragging = true
                                                    path = letterAt(
                                                        down.position.x,
                                                        down.position.y)
                                                        ?.toString() ?: ""
                                                }
                                                if (dragging) {
                                                    swipePath = swipePath + change.position
                                                    val c = letterAt(
                                                        change.position.x,
                                                        change.position.y)
                                                    if (c != null &&
                                                        path.lastOrNull() != c) {
                                                        path += c
                                                    }
                                                    change.consume()
                                                }
                                            }
                                            swipePath = emptyList()
                                            if (dragging) {
                                                swipeLetters = path
                                                finishSwipe()
                                            } else {
                                                // Tap: Shift / normal letter
                                                when {
                                                    row == 2 && px < 1.5f * u2 ->
                                                        KeyHandlers.onKey(Act.Shift)
                                                    else -> {
                                                        val c = letterAt(px, py)
                                                        if (c != null)
                                                            KeyHandlers.onKey(
                                                                Act.Char(c.toString()))
                                                    }
                                                }
                                            }
                                        }
                                    }
                            )
                            Canvas(Modifier.matchParentSize()) {
                                if (swipePath.size > 1) {
                                    val path = Path().apply {
                                        moveTo(swipePath.first().x, swipePath.first().y)
                                        swipePath.drop(1).forEach {
                                            lineTo(it.x, it.y)
                                        }
                                    }
                                    drawPath(path, Emerald.copy(alpha = 0.25f),
                                        style = Stroke(width = 22f, cap = StrokeCap.Round))
                                    drawPath(path, Emerald.copy(alpha = 0.85f),
                                        style = Stroke(width = 9f, cap = StrokeCap.Round))
                                    drawCircle(Emerald.copy(alpha = 0.35f), 34f,
                                        swipePath.last())
                                    drawCircle(Emerald, 12f, swipePath.last())
                                }
                            }
                        }
                        if (swipeLetters.isNotEmpty()) {
                            Text("👆 $swipeLetters", color = Emerald,
                                fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        EnglishRows(keyH, fontSize, shift, ::onKey, bridge)
                    }
                }
                Mode.SYMBOLS -> {
                    KeyRow(
                        keys = listOf("@", "#", "Rs", "%", "&", "-", "+", "(", ")", "/")
                            .map { KeySpec(it, Act.Char(it)) },
                        height = keyH, fontSize = fontSize, shift = shift, onKey = ::onKey, bridge = bridge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Spacer(Modifier.weight(0.5f))
                        listOf(":", ";", "!", "?", "'", "\"", "*", "=").forEach { s ->
                            KeyButton(KeySpec(s, Act.Char(s)), keyH, fontSize, shift, ::onKey, bridge,
                                Modifier.weight(1f))
                        }
                        KeyButton(KeySpec("⌫", Act.Backspace, 1.5f), keyH, fontSize, shift, ::onKey, bridge,
                            Modifier.weight(1.5f))
                    }
                }
                Mode.EDIT -> {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .height(keyH * 3 + 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Chip("◀ Cursor") { bridge.moveCursor(true) }
                            Chip("Cursor ▶") { bridge.moveCursor(false) }
                            Chip("⌫ Delete") { bridge.delete() }
                            Chip("⌦ Aage delete") { bridge.deleteForward() }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Chip("Select All") { bridge.selectAll() }
                            Chip("📄 Copy") { bridge.copy(); loadClips() }
                            Chip("✂️ Cut") { bridge.cut(); loadClips() }
                            Chip("📋 Paste") { bridge.paste() }
                        }
                        Text("Cursor ghumao, text select karke copy/cut karo — copy ki hui cheez 📋 clipboard mein bhi aa jayegi",
                            color = P.gray, fontSize = 12.sp)
                    }
                }
                Mode.CLIPBOARD -> {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .height(keyH * 3 + 12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (clips.isEmpty()) {
                            Text("Clipboard khali hai — kahin se text copy karo, phir yahan ayega",
                                color = P.gray, fontSize = 13.sp,
                                modifier = Modifier.padding(8.dp))
                        }
                        clips.forEach { clip ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(Kb.RadiusTile))
                                    .background(Brush.verticalGradient(listOf(P.keyHi, P.keyLo)))
                                    .border(1.dp, P.edge, RoundedCornerShape(Kb.RadiusTile))
                                    .clickable {
                                        bridge.commit(clip)
                                        mode = Mode.LETTERS
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(clip, color = P.text, fontSize = 13.sp,
                                    maxLines = 2, modifier = Modifier.weight(1f))
                                Text("🗑", fontSize = 14.sp,
                                    modifier = Modifier.clickable {
                                        clips = clips - clip
                                        prefs.edit().putString(
                                            "flutter.clips",
                                            clips.joinToString("\u0001")).apply()
                                    }.padding(6.dp))
                            }
                        }
                    }
                }
                Mode.EMOJI -> {
                    val filtered = if (emojiQuery.isBlank()) emojis
                        else emojis.filter {
                            (emojiKeywords[it] ?: "").contains(
                                emojiQuery.lowercase(), ignoreCase = true)
                        }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(Kb.RadiusTile))
                                .background(Brush.verticalGradient(listOf(P.keyHi, P.keyLo)))
                                .border(1.dp, P.edge, RoundedCornerShape(Kb.RadiusTile))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ABC", color = Emerald, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    mode = Mode.LETTERS
                                    emojiQuery = ""
                                }.padding(end = 8.dp))
                            Text("🔍 " + if (emojiQuery.isEmpty())
                                "Emoji dhoondo: dil, hansi, chai…" else emojiQuery,
                                color = if (emojiQuery.isEmpty()) P.gray else P.text,
                                fontSize = 13.sp, modifier = Modifier.weight(1f))
                            if (emojiQuery.isNotEmpty()) {
                                Text("✕", color = P.gray, fontSize = 15.sp,
                                    modifier = Modifier.clickable { emojiQuery = "" }
                                        .padding(4.dp))
                            }
                        }
                        if (filtered.isEmpty()) {
                            Text("Koi emoji nahi mila — doosra lafz try karo",
                                color = P.gray, fontSize = 13.sp,
                                modifier = Modifier.padding(8.dp)
                                    .height(keyH * 2))
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(8),
                                modifier = Modifier.fillMaxWidth()
                                    .height(keyH * 2 + 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filtered) { e ->
                                    Box(
                                        modifier = Modifier.height(keyH)
                                            .clip(RoundedCornerShape(Kb.RadiusKey))
                                            .background(Brush.verticalGradient(listOf(P.keyHi, P.keyLo)))
                                            .border(1.dp, P.edge, RoundedCornerShape(Kb.RadiusKey))
                                            .clickable { bridge.commit(e) },
                                        contentAlignment = Alignment.Center
                                    ) { Text(e, fontSize = 20.sp) }
                                }
                            }
                        }
                        // Search likhne ke liye choti QWERTY
                        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                row.forEach { c ->
                                    Box(
                                        modifier = Modifier.weight(1f).height(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(P.key)
                                            .clickable { emojiQuery += c },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(c.toString(), color = P.text,
                                            fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                                if (row.startsWith("z")) {
                                    Box(
                                        modifier = Modifier.weight(1.5f).height(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(P.key)
                                            .clickable {
                                                if (emojiQuery.isNotEmpty())
                                                    emojiQuery = emojiQuery.dropLast(1)
                                                else bridge.delete()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) { Text("⌫", color = P.text, fontSize = 14.sp) }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom row: total weight 10 (emoji mode mein nahi)
            if (mode != Mode.EMOJI) Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
            ) {
                if (mode == Mode.LETTERS) {
                    KeyButton(KeySpec("?123", Act.Symbols, 1.5f), keyH, 16.sp, shift, ::onKey, bridge,
                        Modifier.weight(1.5f))
                } else {
                    KeyButton(KeySpec("ABC", Act.Letters, 1.5f), keyH, 16.sp, shift, ::onKey, bridge,
                        Modifier.weight(1.5f))
                }
                KeyButton(KeySpec("😊", Act.Emoji), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(1f))
                KeyButton(KeySpec("🌐", Act.Globe), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .weight(4.5f)
                        .height(keyH)
                        .shadow(2.dp, RoundedCornerShape(Kb.RadiusKey),
                            ambientColor = P.shadow, spotColor = P.shadow)
                        .clip(RoundedCornerShape(Kb.RadiusKey))
                        .background(Brush.verticalGradient(listOf(P.keyHi, P.keyLo)))
                        .border(1.dp, P.edge, RoundedCornerShape(Kb.RadiusKey))
                        .pointerInput(settingsVersion) {
                            detectTapGestures(
                                onPress = { offset ->
                                    // Press-down par foran action: kinare = language, beech = space
                                    when {
                                        offset.x < size.width * 0.25f -> KeyHandlers.cycleLang(-1)
                                        offset.x > size.width * 0.75f -> KeyHandlers.cycleLang(1)
                                        else -> KeyHandlers.onKey(Act.Space)
                                    }
                                    tryAwaitRelease()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("< ${lang.label} >", color = Emerald, fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1,
                        softWrap = false, overflow = TextOverflow.Clip,
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
                KeyButton(KeySpec(".", Act.Char(".")), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(1f))
                KeyButton(KeySpec("⏎", Act.Enter, 2f), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(2f), bg = Emerald)
            }

            // Hide stripe: 48dp touch area, icon 24dp or more
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onKey(Act.Hide) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⌄", color = P.gray, fontSize = 28.sp)
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Chip(
    label: String, onLongClick: (() -> Unit)? = null,
    primary: Boolean = false, width: Dp? = null, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val base = Modifier
        .then(if (width != null) Modifier.width(width) else Modifier)
        .height(34.dp)
        .then(
            if (primary) Modifier.shadow(2.dp, shape,
                ambientColor = P.shadow, spotColor = P.shadow) else Modifier
        )
        .clip(shape)
        .background(
            if (primary) Brush.verticalGradient(listOf(EmeraldHi, Emerald))
            else Brush.verticalGradient(listOf(P.keyHi, P.keyLo))
        )
        .border(1.dp, if (primary) EmeraldLo.copy(alpha = 0.5f) else P.edge, shape)
    Box(
        modifier = (if (onLongClick != null)
            base.combinedClickable(onClick = onClick, onLongClick = onLongClick)
        else base.clickable { onClick() })
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (primary) White else P.text,
            fontSize = 11.sp,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, width: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .width(width)
            .height(30.dp)
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(EmeraldHi, Emerald))
                else Brush.verticalGradient(listOf(P.keyHi, P.keyLo))
            )
            .border(1.dp, if (selected) EmeraldLo.copy(alpha = 0.5f) else P.edge, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) White else P.text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EnglishRows(
    keyH: Dp, fontSize: androidx.compose.ui.unit.TextUnit,
    shift: ShiftState, onKey: (Act) -> Unit, bridge: KeyboardInputBridge
) {
    val upper = shift != ShiftState.OFF
    fun letter(c: String) = KeySpec(if (upper) c.uppercase() else c, Act.Char(c))

    KeyRow("qwertyuiop".map { letter(it.toString()) }, keyH, fontSize, shift, onKey, bridge)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
    ) {
        Spacer(Modifier.weight(0.5f))
        "asdfghjkl".forEach { c ->
            KeyButton(letter(c.toString()), keyH, fontSize, shift, onKey, bridge, Modifier.weight(1f))
        }
        Spacer(Modifier.weight(0.5f))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
    ) {
        val shiftLabel = if (shift == ShiftState.CAPS) "⇪" else "⇧"
        KeyButton(
            KeySpec(shiftLabel, Act.Shift, 1.5f), keyH, fontSize, shift, onKey, bridge,
            Modifier.weight(1.5f),
            bg = if (shift == ShiftState.OFF) P.key else Emerald
        )
        "zxcvbnm".forEach { c ->
            KeyButton(letter(c.toString()), keyH, fontSize, shift, onKey, bridge, Modifier.weight(1f))
        }
        KeyButton(KeySpec("⌫", Act.Backspace, 1.5f), keyH, fontSize, shift, onKey, bridge,
            Modifier.weight(1.5f))
    }
}

@Composable
private fun ScriptRows(
    rows: List<List<String>>,
    keyH: Dp, fontSize: androidx.compose.ui.unit.TextUnit,
    shift: ShiftState, onKey: (Act) -> Unit, bridge: KeyboardInputBridge
) {
    rows.forEachIndexed { index, row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
        ) {
            row.forEach { c ->
                KeyButton(KeySpec(c, Act.Char(c)), keyH, fontSize, shift, onKey, bridge,
                    Modifier.weight(1f))
            }
            if (index == 2) {
                KeyButton(KeySpec("⌫", Act.Backspace, 1.5f), keyH, fontSize, shift, onKey, bridge,
                    Modifier.weight(1.5f))
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<KeySpec>, height: Dp, fontSize: androidx.compose.ui.unit.TextUnit,
    shift: ShiftState, onKey: (Act) -> Unit, bridge: KeyboardInputBridge
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Kb.Gap)
    ) {
        keys.forEach { spec ->
            KeyButton(spec, height, fontSize, shift, onKey, bridge, Modifier.weight(spec.weight))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyButton(
    spec: KeySpec, height: Dp, fontSize: androidx.compose.ui.unit.TextUnit,
    shift: ShiftState, onKey: (Act) -> Unit, bridge: KeyboardInputBridge,
    modifier: Modifier = Modifier, bg: Color = P.key
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    var pressed by remember { mutableStateOf(false) }
    val kbVersion = KeyHandlers.version

    val clickModifier = if (spec.act == Act.Backspace) {
        Modifier.pointerInput(spec.act, kbVersion) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    val start = System.currentTimeMillis()
                    repeatJob?.cancel()
                    repeatJob = scope.launch {
                        delay(400)
                        while (isActive) {
                            bridge.delete()
                            delay(60)
                        }
                    }
                    tryAwaitRelease()
                    pressed = false
                    repeatJob?.cancel()
                    if (System.currentTimeMillis() - start < 400) {
                        KeyHandlers.onKey(Act.Backspace)
                    }
                }
            )
        }
    } else {
        // Press-down par foran type ho, ungli uthane ka wait nahi
        Modifier.pointerInput(spec.act, kbVersion) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    if (VibrationOn) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    KeyHandlers.onKey(spec.act)
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
    }

    val accent = bg == Emerald
    val shape = RoundedCornerShape(Kb.RadiusKey)
    val top = if (accent) EmeraldHi else P.keyHi
    val bottom = if (accent) Emerald else P.keyLo
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f, label = "keyPress"
    )

    Box(
        modifier = modifier
            .height(height)
            .scale(pressScale)
            .shadow(
                elevation = if (pressed) 1.dp else 2.dp,
                shape = shape,
                ambientColor = P.shadow,
                spotColor = P.shadow
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.dp, if (accent) EmeraldLo.copy(alpha = 0.5f) else P.edge, shape)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            spec.label,
            color = if (accent) White else if (pressed) Emerald else P.text,
            fontSize = fontSize,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center, maxLines = 1
        )
    }
}
