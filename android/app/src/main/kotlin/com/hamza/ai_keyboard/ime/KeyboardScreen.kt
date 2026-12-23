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
import java.util.Locale
import androidx.core.content.ContextCompat
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class Palette(
    val bg: Color, val key: Color, val text: Color, val gray: Color
)

private val DarkPalette = Palette(Color(0xFF17181A), Color(0xFF2E2F33), Color.White, Color(0xFFB8BCC4))
private val EmeraldPalette = Palette(Color(0xFFF4F1E6), Color.White, Color(0xFF1D3529), Color(0xFF5A6B60))
private val NeonPalette = Palette(Color(0xFF160B2E), Color(0xFF2A1454), Color(0xFFF0E6FF), Color(0xFFB9A8D9))

private var P: Palette = DarkPalette
private var VibrationOn: Boolean = true

private val EnterBlue = Color(0xFF2F7BFF)
private val Emerald = Color(0xFF0E7A5C)
private val White = Color.White

private enum class Lang(val label: String) {
    EN("EN"), ROMAN("Roman Urdu"), URDU("اردو")
}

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
    Lang.EN to listOf("about","after","again","all","also","always","another","any","ask","back","because","been","before","being","between","both","but","buy","can","could","day","did","does","doing","done","down","each","even","every","feel","find","first","food","free","get","give","going","gone","got","had","has","her","him","his","how","into","its","keep","kind","last","later","let","life","little","look","made","man","may","mean","might","money","most","move","must","name","need","never","next","not","now","number","off","often","once","one","other","our","out","own","part","people","place","point","put","read","really","right","room","same","say","see","seem","she","should","show","side","since","sit","something","soon","sorry","still","sure","tell","thing","think","those","three","through","too","try","turn","two","under","until","upon","use","used","wait","walk","water","way","week","what","where","which","while","who","why","without","word","world","would","write","year","young","welcome","congratulations","birthday","afternoon","care","miss","computer","keyboard","mobile","internet","office","meeting","project","application","developer","software","thank","book","letter"),
    Lang.ROMAN to listOf("ammi","abbu","behan","beta","beti","baba","mama","chacha","khala","phupho","subah","sham","raat","din","hafta","mahina","saal","waqt","der","jaldi","khana","pani","chai","roti","salan","chawal","gosht","sabzi","phal","doodh","school","college","daftar","bazar","sheher","gaon","mohalla","gali","sarak","mobile","phone","message","call","tasveer","video","internet","computer","keyboard","bura","bara","chota","naya","purana","garam","thanda","mushkil","asan","khush","udas","thaka","bimar","mazboot","kamzor","tez","ahista","ana","jana","peena","sona","uthna","bethna","chalna","dorna","likhna","parhna","sunna","bolna","dekhna","samajhna","sochna","chahna","dena","lena","mubarak","salgirah","khushi","gham","mohabbat","dosti","rishta","shadi","bacha","paisa","rupay","mehnga","sasta","qimat","dukan","cheez","saman","kapre"),
    Lang.URDU to listOf("امی","ابو","بہن","بیٹا","بیٹی","بابا","ماما","چچا","صبح","شام","رات","دن","ہفتہ","مہینہ","سال","وقت","دیر","جلدی","کھانا","پانی","چائے","روٹی","سالن","چاول","گوشت","سبزی","پھل","دودھ","اسکول","کالج","دفتر","بازار","شہر","گاؤں","محلہ","گلی","سڑک","موبائل","فون","پیغام","تصویر","ویڈیو","انٹرنیٹ","کمپیوٹر","برا","بڑا","چھوٹا","نیا","پرانا","گرم","ٹھنڈا","مشکل","آسان","خوش","اداس","تھکا","بیمار","آنا","جانا","پینا","سونا","اٹھنا","بیٹھنا","چلنا","دوڑنا","لکھنا","پڑھنا","سننا","بولنا","دیکھنا","سمجھنا","سوچنا","چاہنا","دینا","لینا","مبارک","سالگرہ","خوشی","غم","محبت","دوستی","رشتہ","شادی","بچہ","پیسہ","روپے","مہنگا","سستا","قیمت","دکان","چیز","سامان","کپڑے","کتاب","قلم","کاغذ")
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
    "mein" to "mein", "hai" to "hai", "hain" to "hain"
).filter { it.key != it.value }

private val romanMarkers = listOf(
    "hai", "hain", "kya", "aur", "mera", "tum", "aap", "nahi",
    "bhai", "kal", "aaj", "abhi", "kaam", "baat", "shukriya",
    "theek", "acha", "kyun", "kahan", "kaise", "bohat", "chahiye"
)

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

    // AI suggestions: type karne ke ~1 second baad, context dekh kar 3 words
    LaunchedEffect(currentWord, lang) {
        aiSuggestions = emptyList()
        if (sensitive || !suggestionsOn || currentWord.length < 2) return@LaunchedEffect
        delay(900)
        val key = prefs.getString("flutter.gemini_key", "") ?: ""
        val todayS = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val countS = if (prefs.getString("flutter.ai_date", "") == todayS)
            prefs.getLong("flutter.ai_count", 0L) else 0L
        if (countS >= 50) return@LaunchedEffect
        val contextText = bridge.textBeforeCursor().takeLast(120)
        val langName = when (lang) {
            Lang.ROMAN -> "Roman Urdu (English letters). Roman Urdu is NOT Hindi."
            Lang.URDU -> "Urdu script (Pakistani Urdu). Do NOT use Hindi/Devanagari."
            Lang.EN -> "English"
        }
        val prompt = "You are the suggestion engine of a Pakistani keyboard. " +
            "The user is typing in $langName. Text so far: \"$contextText\" " +
            "The last incomplete word is \"$currentWord\". " +
            "Give exactly 3 single-word completions or corrections for that word, " +
            "in the same language and script, most likely first. " +
            "Reply with ONLY the 3 words, one per line, no numbers, nothing else."
        AiClient.ask(key, prompt).onSuccess { reply ->
            prefs.edit()
                .putString("flutter.ai_date", todayS)
                .putLong("flutter.ai_count", countS + 1)
                .apply()
            aiSuggestions = reply.lines()
                .map { it.trim().trim('.', ',', '1', '2', '3', ')', '-') }
                .filter { it.isNotEmpty() && !it.contains(' ') }
                .distinct()
                .take(3)
        }
    }
    val scope = rememberCoroutineScope()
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

    fun readAloud() {
        if (speaking) {
            tts?.stop()
            speaking = false
            return
        }
        val text = bridge.textBeforeCursor().trim()
        if (text.isEmpty()) {
            Toast.makeText(context, "Pehle kuch likho, phir 🔊 dabao",
                Toast.LENGTH_SHORT).show()
            return
        }
        val engine = tts ?: TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                Toast.makeText(context, "Awaz wala system nahi mila",
                    Toast.LENGTH_LONG).show()
            }
        }.also { tts = it }
        val locale = if (lang == Lang.EN) Locale.US else Locale("ur", "PK")
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(context,
                "Urdu awaz phone mein nahi hai — Settings se Urdu voice download karo",
                Toast.LENGTH_LONG).show()
            return
        }
        speaking = true
        engine.setOnUtteranceProgressListener(
            object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { speaking = false }
                @Deprecated("deprecated")
                override fun onError(id: String?) { speaking = false }
            })
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "read-aloud")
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
                    bridge.commit(text + " ")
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
                val target = when (targetLang) {
                    "roman" -> "Roman Urdu (Urdu written in English letters, like: bhai kal ana hai). " +
                        "Do NOT use Urdu script and do NOT use Hindi words."
                    "urdu" -> "Urdu script (Pakistani Urdu, Nastaliq style words). " +
                        "Do NOT use Hindi/Devanagari script."
                    else -> "natural English"
                }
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
            else -> {
                val target = when (targetLang) {
                    "roman" -> "Roman Urdu (English letters)"
                    "urdu" -> "Urdu script"
                    else -> "English"
                }
                "Write 3 short, natural replies to this message in $target. " +
                    "Roman Urdu is NOT Hindi. " +
                    toneText + "Number them 1. 2. 3. each on its own line, nothing else.\n\nMessage: $text"
            }
        }
        aiKind = kind
        aiOriginal = text
        aiTitle = when (kind) {
            "translate" -> "✨ AI Translate"
            "improve" -> "✍️ Improve"
            else -> "💬 Smart Replies"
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
        val order = listOf(Lang.EN, Lang.ROMAN, Lang.URDU)
        val index = order.indexOf(lang)
        lang = order[(index + direction + order.size) % order.size]
        mode = Mode.LETTERS
        shift = ShiftState.OFF
        currentWord = ""
        prefs.edit().putString(
            "flutter.default_lang",
            when (lang) { Lang.ROMAN -> "roman"; Lang.URDU -> "urdu"; Lang.EN -> "en" }
        ).apply()
        Toast.makeText(context, lang.label, Toast.LENGTH_SHORT).show()
    }

    fun onKey(act: Act) {
        when (act) {
            is Act.Char -> {
                var text = act.text
                if (lang != Lang.URDU && text.length == 1 && text[0].isLetter()) {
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
            Act.Backspace -> { bridge.delete(); currentWord = currentWord.dropLast(1) }
            Act.Symbols -> mode = Mode.SYMBOLS
            Act.Letters -> mode = Mode.LETTERS
            Act.Emoji -> mode = Mode.EMOJI
            Act.Globe -> cycleLang(1)
            Act.Space -> {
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
                // Auto language: Roman Urdu ke khaas alfaaz dikhen to mode badal do
                val words = bridge.textBeforeCursor().lowercase()
                    .split(Regex("[^a-z]+")).filter { it.isNotEmpty() }
                val romanHits = words.count { it in romanMarkers }
                if (romanHits >= 2 && lang == Lang.EN) {
                    lang = Lang.ROMAN
                    prefs.edit().putString("flutter.default_lang", "roman").apply()
                    Toast.makeText(context, "Roman Urdu mode", Toast.LENGTH_SHORT).show()
                }
                currentWord = ""
            }
            Act.Enter -> { bridge.enter(); currentWord = "" }
            Act.Hide -> bridge.hide()
        }
    }

    // Tap handlers keep running across recompositions: call the latest ones
    KeyHandlers.onKey = { act -> onKey(act) }
    KeyHandlers.cycleLang = { dir -> cycleLang(dir) }
    KeyHandlers.version = settingsVersion

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(P.bg)
    ) {
        val maxW = maxWidth
        val landscape = maxW > 600.dp
        val keyH: Dp = when {
            landscape -> 36.dp
            maxW < 340.dp -> 42.dp
            maxW > 480.dp -> 50.dp
            else -> 46.dp
        }
        val numberH: Dp = if (landscape) 26.dp else 30.dp
        val fontSize = if (maxW < 340.dp) 16.sp else 19.sp

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // AI result panel
            if (aiTitle.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(P.key)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(aiTitle, color = Emerald, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("✕", color = P.gray, fontSize = 16.sp,
                            modifier = Modifier.clickable { aiTitle = "" }.padding(4.dp))
                    }
                    if (aiLoading) {
                        Text("AI soch raha hai…", color = P.text, fontSize = 14.sp)
                    } else if (aiKind == "replies" && aiResult.isNotEmpty() &&
                        !aiResult.startsWith("⚠️")) {
                        // Har reply alag card: jis par tap karo, sirf wahi lagega
                        val options = aiResult
                            .split(Regex("(?m)^\\s*[123][.)]\\s*"))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        Text("Jo reply pasand aye, us par tap karo:",
                            color = P.gray, fontSize = 12.sp)
                        options.forEach { option ->
                            Box(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(P.bg)
                                    .clickable {
                                        bridge.replaceBeforeCursor(aiOriginal, option)
                                        lastInserted = option
                                        lastOriginal = aiOriginal
                                        aiTitle = ""
                                        currentWord = ""
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(option, color = P.text, fontSize = 14.sp)
                            }
                        }
                        Chip("Band karo") { aiTitle = "" }
                    } else {
                        Text(aiResult, color = P.text, fontSize = 14.sp, maxLines = 3)
                        if (aiResult.isNotEmpty() && !aiResult.startsWith("⚠️")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Chip("Insert") {
                                    bridge.replaceBeforeCursor(aiOriginal, aiResult)
                                    lastInserted = aiResult
                                    lastOriginal = aiOriginal
                                    aiTitle = ""
                                    currentWord = ""
                                }
                                Chip("Band karo") { aiTitle = "" }
                            }
                        }
                    }
                }
            }
            // Target language selector (sirf AI panel ke sath, warna row nahi)
            if (!sensitive && aiTitle.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("🎯 Jawab:", color = P.gray, fontSize = 12.sp)
                    listOf("en" to "English", "roman" to "Roman", "urdu" to "اردو").forEach { (code, label) ->
                        val selected = targetLang == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Emerald else P.key)
                                .clickable {
                                    targetLang = code
                                    prefs.edit().putString("flutter.target_lang", code).apply()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                label,
                                color = if (selected) White else P.text,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
            // Tone selector (sirf AI panel ke sath)
            if (!sensitive && aiTitle.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("🎭 Tone:", color = P.gray, fontSize = 12.sp)
                    listOf("friendly" to "Friendly", "professional" to "Professional", "formal" to "Formal")
                        .forEach { (code, label) ->
                            val selected = tone == code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) Emerald else P.key)
                                    .clickable {
                                        tone = code
                                        prefs.edit().putString("flutter.tone", code).apply()
                                        if (aiKind.isNotEmpty()) runAi(aiKind)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(label, color = if (selected) White else P.text, fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                }
            }
            // Toolbar
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (mode == Mode.CLIPBOARD) Emerald else P.key)
                        .clickable {
                            loadClips()
                            mode = if (mode == Mode.CLIPBOARD) Mode.LETTERS
                                else Mode.CLIPBOARD
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text("📋", fontSize = 14.sp)
                }
                if (!sensitive) {
                    if (lastOriginal.isNotEmpty()) {
                        Chip("↩ Restore") {
                            bridge.replaceBeforeCursor(lastInserted, lastOriginal)
                            lastOriginal = ""
                            lastInserted = ""
                            currentWord = ""
                        }
                    }
                    Chip("✨ AI") { runAi("translate") }
                    Chip("✍️ Improve") { runAi("improve") }
                    Chip("💬 Reply") { runAi("replies") }
                    Chip(if (listening) "🔴 Sun raha" else "🎤 Mic") {
                        if (!listening) startVoice()
                    }
                    Chip(if (speaking) "⏹️ Roko" else "🔊 Suno") { readAloud() }
                    Chip(if (swipeMode) "👆 Swipe ON" else "👆 Swipe") {
                        swipeMode = !swipeMode
                        if (swipeMode) Toast.makeText(context,
                            "Swipe mode ON — letters par ungli ghaseeto",
                            Toast.LENGTH_SHORT).show()
                    }
                    Chip("✏️ Edit") {
                        mode = if (mode == Mode.EDIT) Mode.LETTERS else Mode.EDIT
                    }
                }
            }

            // Suggestion strip
            if (suggestionsOn && !sensitive && mode == Mode.LETTERS) {
                val list = (wordlists[lang] ?: emptyList()) + (extraWords[lang] ?: emptyList())
                val prefix = list.filter {
                    it.startsWith(currentWord, ignoreCase = true) && it != currentWord
                }
                val contains = list.filter {
                    it.contains(currentWord, ignoreCase = true) && it != currentWord
                }
                val localFound = when {
                    currentWord.isEmpty() -> list.take(3)
                    prefix.isNotEmpty() -> prefix.take(3)
                    contains.isNotEmpty() -> contains.take(3)
                    else -> list.take(3)
                }
                val found = if (aiSuggestions.isNotEmpty()) aiSuggestions else localFound
                Row(
                    modifier = Modifier.fillMaxWidth().height(30.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    found.forEach { word ->
                        Box(
                            modifier = Modifier.weight(1f).height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    bridge.replaceWord(currentWord, word)
                                    currentWord = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(word, color = Emerald, fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold)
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
                    if (lang == Lang.URDU) {
                        UrduRows(keyH, fontSize, shift, ::onKey, bridge)
                    } else if (swipeMode) {
                        Box {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                EnglishRows(keyH, fontSize, shift, ::onKey, bridge)
                            }
                            Box(
                                modifier = Modifier.matchParentSize()
                                    .pointerInput(lang) {
                                        val gap = 4.dp.toPx()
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(P.key)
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(P.key)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(P.key)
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
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(P.key)
                                            .clickable { emojiQuery += c },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(c.toString(), color = P.text,
                                            fontSize = 14.sp)
                                    }
                                }
                                if (row.startsWith("z")) {
                                    Box(
                                        modifier = Modifier.weight(1.5f).height(32.dp)
                                            .clip(RoundedCornerShape(6.dp))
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        .weight(3.5f)
                        .height(keyH)
                        .clip(RoundedCornerShape(8.dp))
                        .background(P.key)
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
                    Text("< ${lang.label} >", color = Emerald, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                KeyButton(KeySpec(".", Act.Char(".")), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(1f))
                KeyButton(KeySpec("⏎", Act.Enter, 2f), keyH, fontSize, shift, ::onKey, bridge,
                    Modifier.weight(2f), bg = EnterBlue)
            }

            // Hide stripe
            Row(
                modifier = Modifier.fillMaxWidth().height(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⌄", color = P.gray, fontSize = 16.sp,
                    modifier = Modifier.clickable { onKey(Act.Hide) }.padding(horizontal = 14.dp))
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Chip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Emerald, Color(0xFF12A37C))))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(label, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Spacer(Modifier.weight(0.5f))
        "asdfghjkl".forEach { c ->
            KeyButton(letter(c.toString()), keyH, fontSize, shift, onKey, bridge, Modifier.weight(1f))
        }
        Spacer(Modifier.weight(0.5f))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
private fun UrduRows(
    keyH: Dp, fontSize: androidx.compose.ui.unit.TextUnit,
    shift: ShiftState, onKey: (Act) -> Unit, bridge: KeyboardInputBridge
) {
    val rows = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ہ", "خ", "ح"),
        listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
        listOf("ج", "چ", "ط", "ز", "ر", "ذ", "ڈ", "د", "پ"),
        listOf("و", "ڑ", "ے", "گ", "ھ", "ں", "ؤ", "ئ", "آ", "۔")
    )
    rows.forEachIndexed { index, row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
    val kbVersion = KeyHandlers.version

    val clickModifier = if (spec.act == Act.Backspace) {
        Modifier.pointerInput(spec.act, kbVersion) {
            detectTapGestures(
                onPress = {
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
                    if (VibrationOn) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    KeyHandlers.onKey(spec.act)
                    tryAwaitRelease()
                }
            )
        }
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            spec.label, color = if (bg == EnterBlue || bg == Emerald) White else P.text, fontSize = fontSize,
            textAlign = TextAlign.Center, maxLines = 1
        )
    }
}
