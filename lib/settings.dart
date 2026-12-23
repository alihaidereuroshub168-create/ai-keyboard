// Settings shared with the native keyboard.
//
// The keyboard reads and writes the same preferences file
// ("ai_keyboard_settings") in its own SharedPreferences. The two stay in step.
import 'package:shared_preferences/shared_preferences.dart';

enum AppTheme { emeraldLight, dark, neon }

enum LayoutMode { english, romanUrdu, urdu }

class Settings {
  Settings._();
  static final Settings instance = Settings._();

  static const _themeKey = 'theme';
  static const _layoutKey = 'layout_mode';
  static const _suggestionsKey = 'suggestions_enabled';
  static const _vibrationKey = 'vibration_enabled';

  SharedPreferences? _prefs;

  AppTheme theme = AppTheme.emeraldLight;
  LayoutMode layout = LayoutMode.english;
  bool suggestionsEnabled = true;
  bool vibrationEnabled = true;
  bool loaded = false;

  Future<void> load() async {
    _prefs ??= await SharedPreferences.getInstance();
    final name = _prefs!.getString(_themeKey) ?? 'emerald_light';
    theme = switch (name) {
      'dark' => AppTheme.dark,
      'neon' => AppTheme.neon,
      _ => AppTheme.emeraldLight,
    };
    final layoutName = _prefs!.getString(_layoutKey) ?? 'en';
    layout = switch (layoutName) {
      'roman_urdu' => LayoutMode.romanUrdu,
      'ur' => LayoutMode.urdu,
      _ => LayoutMode.english,
    };
    suggestionsEnabled = _prefs!.getBool(_suggestionsKey) ?? true;
    vibrationEnabled = _prefs!.getBool(_vibrationKey) ?? true;
    loaded = true;
  }

  Future<void> setTheme(AppTheme value) async {
    theme = value;
    await _prefs?.setString(
      _themeKey,
      switch (value) {
        AppTheme.dark => 'dark',
        AppTheme.neon => 'neon',
        AppTheme.emeraldLight => 'emerald_light',
      },
    );
  }

  Future<void> setLayout(LayoutMode value) async {
    layout = value;
    await _prefs?.setString(
      _layoutKey,
      switch (value) {
        LayoutMode.romanUrdu => 'roman_urdu',
        LayoutMode.urdu => 'ur',
        LayoutMode.english => 'en',
      },
    );
  }

  Future<void> setSuggestionsEnabled(bool value) async {
    suggestionsEnabled = value;
    await _prefs?.setBool(_suggestionsKey, value);
  }

  Future<void> setVibrationEnabled(bool value) async {
    vibrationEnabled = value;
    await _prefs?.setBool(_vibrationKey, value);
  }
}
