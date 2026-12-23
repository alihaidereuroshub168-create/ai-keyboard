import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() => runApp(const AiKeyboardApp());

const emerald = Color(0xFF0E7A5C);
const emeraldBright = Color(0xFF12A37C);
const deepEmerald = Color(0xFF0D4A37);
const gold = Color(0xFFC79A2E);
const cream = Color(0xFFFAF7EC);
const cardBorder = Color(0xFFE9E0C6);
const ink = Color(0xFF1D3529);

class AiKeyboardApp extends StatelessWidget {
  const AiKeyboardApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'AI Multilingual Keyboard',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        scaffoldBackgroundColor: cream,
        colorScheme: ColorScheme.fromSeed(seedColor: emerald),
        useMaterial3: true,
      ),
      home: const HomeScreen(),
    );
  }
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  static const channel = MethodChannel('com.hamza.ai_keyboard/settings');

  bool enabled = false;
  bool selected = false;

  String theme = 'dark';
  String defaultLang = 'en';
  bool suggestions = true;
  bool vibration = true;

  bool romanToEnglish = true;
  bool urduToEnglish = true;
  bool englishToUrdu = true;
  bool autoDetect = true;
  final TextEditingController _keyController = TextEditingController();
  bool keySaved = false;
  int aiCount = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _load();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _checkStatus();
  }

  Future<void> _load() async {
    final prefs = await SharedPreferences.getInstance();
    setState(() {
      theme = prefs.getString('theme') ?? 'dark';
      defaultLang = prefs.getString('default_lang') ?? 'en';
      suggestions = prefs.getBool('suggestions') ?? true;
      vibration = prefs.getBool('vibration') ?? true;
      romanToEnglish = prefs.getBool('roman_to_english') ?? true;
      urduToEnglish = prefs.getBool('urdu_to_english') ?? true;
      englishToUrdu = prefs.getBool('english_to_urdu') ?? true;
      autoDetect = prefs.getBool('auto_detect') ?? true;
      final savedKey = prefs.getString('gemini_key') ?? '';
      final today = DateTime.now();
      final todayStr =
          '${today.year}-${today.month.toString().padLeft(2, '0')}-${today.day.toString().padLeft(2, '0')}';
      aiCount = (prefs.getString('ai_date') == todayStr)
          ? (prefs.getInt('ai_count') ?? 0)
          : 0;
      _keyController.text = savedKey;
      keySaved = savedKey.isNotEmpty;
    });
    _checkStatus();
  }

  Future<void> _checkStatus() async {
    try {
      final e = await channel.invokeMethod<bool>('isEnabled') ?? false;
      final s = await channel.invokeMethod<bool>('isSelected') ?? false;
      if (mounted) {
        setState(() {
          enabled = e;
          selected = s;
        });
      }
    } catch (_) {}
  }

  Future<void> _save(String key, Object value) async {
    final prefs = await SharedPreferences.getInstance();
    if (value is String) await prefs.setString(key, value);
    if (value is bool) await prefs.setBool(key, value);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        backgroundColor: cream,
        elevation: 0,
        title: const Text(
          'AI Multilingual Keyboard',
          style: TextStyle(color: deepEmerald, fontWeight: FontWeight.bold),
        ),
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          _enableCard(),
          const SizedBox(height: 16),
          _testCard(),
          const SizedBox(height: 16),
          _languagesCard(),
          const SizedBox(height: 16),
          _settingsCard(),
          const SizedBox(height: 16),
          _apiKeyCard(),
          _freePlanCard(),
          const SizedBox(height: 16),
          _privacyCard(),
          const SizedBox(height: 24),
        ],
      ),
    );
  }

  Widget _card({required String title, required List<Widget> children}) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(19),
        border: Border.all(color: cardBorder),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: const TextStyle(
              fontSize: 17,
              fontWeight: FontWeight.bold,
              color: deepEmerald,
            ),
          ),
          const SizedBox(height: 12),
          ...children,
        ],
      ),
    );
  }

  Widget _step(int n, String text, bool done) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: Row(
        children: [
          CircleAvatar(
            radius: 14,
            backgroundColor: done ? emerald : cardBorder,
            child: Icon(
              done ? Icons.check : Icons.circle,
              size: done ? 16 : 8,
              color: Colors.white,
            ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Text('$n. $text', style: const TextStyle(color: ink)),
          ),
        ],
      ),
    );
  }

  Widget _enableCard() {
    return _card(
      title: 'Keyboard on karo',
      children: [
        _step(1, 'Settings mein AI Multilingual Keyboard ON karo', enabled),
        _step(2, 'Isay apna default keyboard select karo', selected),
        _step(3, 'Neeche test box mein likh kar dekho', enabled && selected),
        const SizedBox(height: 6),
        Row(
          children: [
            Expanded(
              child: ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: emerald,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(vertical: 14),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14),
                  ),
                ),
                onPressed: () => channel.invokeMethod('openImeSettings'),
                child: const Text('Settings kholo'),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: OutlinedButton(
                style: OutlinedButton.styleFrom(
                  foregroundColor: emerald,
                  side: const BorderSide(color: emerald),
                  padding: const EdgeInsets.symmetric(vertical: 14),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14),
                  ),
                ),
                onPressed: () => channel.invokeMethod('showPicker'),
                child: const Text('Keyboard chuno'),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _testCard() {
    return _card(
      title: 'Yahan test karo',
      children: [
        const TextField(
          maxLines: 3,
          decoration: InputDecoration(
            hintText: 'Yahan likho… Roman Urdu, اردو ya English',
            border: OutlineInputBorder(
              borderRadius: BorderRadius.all(Radius.circular(14)),
            ),
          ),
        ),
      ],
    );
  }

  Widget _toggle(
    String title,
    String subtitle,
    bool value,
    ValueChanged<bool> onChanged,
  ) {
    return SwitchListTile(
      contentPadding: EdgeInsets.zero,
      activeThumbColor: emerald,
      title: Text(title, style: const TextStyle(color: ink)),
      subtitle: Text(subtitle),
      value: value,
      onChanged: onChanged,
    );
  }

  Widget _languagesCard() {
    return _card(
      title: 'Languages',
      children: [
        _toggle(
          'Roman Urdu → English',
          'AI translation ke liye',
          romanToEnglish,
          (v) {
            setState(() => romanToEnglish = v);
            _save('roman_to_english', v);
          },
        ),
        _toggle('اردو → English', 'AI translation ke liye', urduToEnglish, (v) {
          setState(() => urduToEnglish = v);
          _save('urdu_to_english', v);
        }),
        _toggle('English → اردو', 'AI translation ke liye', englishToUrdu, (v) {
          setState(() => englishToUrdu = v);
          _save('english_to_urdu', v);
        }),
        _toggle('Auto detection', 'Language khud pehchano', autoDetect, (v) {
          setState(() => autoDetect = v);
          _save('auto_detect', v);
        }),
      ],
    );
  }

  Widget _choiceRow(
    String label,
    List<(String, String)> options,
    String value,
    ValueChanged<String> onChanged,
  ) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label, style: const TextStyle(color: ink)),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            children: options.map((o) {
              final active = o.$1 == value;
              return ChoiceChip(
                label: Text(o.$2),
                selected: active,
                selectedColor: emerald,
                labelStyle: TextStyle(color: active ? Colors.white : ink),
                onSelected: (_) => onChanged(o.$1),
              );
            }).toList(),
          ),
        ],
      ),
    );
  }

  Widget _settingsCard() {
    return _card(
      title: 'Keyboard settings',
      children: [
        _choiceRow(
          'Theme',
          const [
            ('dark', 'Dark'),
            ('emerald', 'Emerald Light'),
            ('neon', 'Neon'),
          ],
          theme,
          (v) {
            setState(() => theme = v);
            _save('theme', v);
          },
        ),
        _choiceRow(
          'Default language',
          const [('en', 'English'), ('roman', 'Roman Urdu'), ('urdu', 'اردو')],
          defaultLang,
          (v) {
            setState(() => defaultLang = v);
            _save('default_lang', v);
          },
        ),
        _toggle(
          'Suggestions',
          'Type karte waqt words ki suggestion',
          suggestions,
          (v) {
            setState(() => suggestions = v);
            _save('suggestions', v);
          },
        ),
        _toggle('Vibration', 'Key dabane par halki vibration', vibration, (v) {
          setState(() => vibration = v);
          _save('vibration', v);
        }),
      ],
    );
  }

  Widget _apiKeyCard() {
    return _card(
      title: 'AI API Key (Free)',
      children: [
        const Text(
          'Google AI Studio se free key bana kar yahan paste karo. '
          'Key sirf is phone mein rehti hai, kahin bheji nahi jati.',
          style: TextStyle(color: ink, height: 1.5),
        ),
        const SizedBox(height: 10),
        TextField(
          controller: _keyController,
          obscureText: true,
          decoration: const InputDecoration(
            border: OutlineInputBorder(),
            hintText: 'AIza...',
            labelText: 'Gemini API key',
          ),
        ),
        const SizedBox(height: 10),
        SizedBox(
          width: double.infinity,
          child: ElevatedButton(
            onPressed: () async {
              await _save('gemini_key', _keyController.text.trim());
              setState(() => keySaved = _keyController.text.trim().isNotEmpty);
            },
            child: Text(
              keySaved ? 'Key save hai ✓ Dobara save karo' : 'Key save karo',
            ),
          ),
        ),
      ],
    );
  }

  Widget _freePlanCard() {
    return _card(
      title: 'Free Plan',
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text(
              '\$0 / month',
              style: TextStyle(
                fontSize: 20,
                fontWeight: FontWeight.bold,
                color: deepEmerald,
              ),
            ),
            Text('AI: $aiCount / 50 aaj', style: const TextStyle(color: ink)),
          ],
        ),
        const SizedBox(height: 10),
        ClipRRect(
          borderRadius: BorderRadius.circular(8),
          child: LinearProgressIndicator(
            value: aiCount / 50,
            minHeight: 10,
            backgroundColor: cardBorder,
            color: gold,
          ),
        ),
        const SizedBox(height: 8),
        const Text(
          'Roz 50 AI istemal bilkul free. Koi card nahi chahiye.',
          style: TextStyle(color: ink),
        ),
        const SizedBox(height: 12),
        SizedBox(
          width: double.infinity,
          child: OutlinedButton.icon(
            onPressed: () => channel.invokeMethod('requestMicPermission'),
            icon: const Icon(Icons.mic),
            label: const Text('Mic permission do (voice typing)'),
          ),
        ),
      ],
    );
  }

  Widget _privacyCard() {
    return _card(
      title: 'Privacy',
      children: [
        const Text(
          'Text server par sirf tab jata hai jab aap AI button dabayein. '
          'Password fields mein AI bilkul off. Aap ka text store nahi hota.',
          style: TextStyle(color: ink, height: 1.5),
        ),
      ],
    );
  }
}
