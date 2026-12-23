// Design tokens from the approved prototype v2 "Emerald + Gold".
//
// Colors (light):
//  background      #FAF7EC
//  keyboard gradient #F4F1E6 -> #E9E4D2
//  primary emerald #0E7A5C, bright #12A37C, deep #0D4A37
//  gold            #C79A2E, light border #D9C27A / #E9E0C6
//  keys            #FFFFFF, key text #1D3529
//  suggestion      #0E7A5C
//
// Dark: background #141B31, keys #232F5C, text #EEF1FF.
// Neon: background #160B2E, keys #2A1454, text #F0E6FF.
import 'package:ai_keyboard/settings.dart';
import 'package:flutter/material.dart';

class AppColors {
  AppColors._();

  static const ivory = Color(0xFFFAF7EC);
  static const gradientTop = Color(0xFFF4F1E6);
  static const gradientBottom = Color(0xFFE9E4D2);
  static const emerald = Color(0xFF0E7A5C);
  static const brightEmerald = Color(0xFF12A37C);
  static const deepEmerald = Color(0xFF0D4A37);
  static const gold = Color(0xFFC79A2E);
  static const lightGold = Color(0xFFD9C27A);
  static const cardBorder = Color(0xFFE9E0C6);
  static const keyWhite = Color(0xFFFFFFFF);
  static const keyText = Color(0xFF1D3529);
  static const darkBackground = Color(0xFF141B31);
  static const darkKey = Color(0xFF232F5C);
  static const darkText = Color(0xFFEEF1FF);
  static const neonBackground = Color(0xFF160B2E);
  static const neonKey = Color(0xFF2A1454);
  static const neonText = Color(0xFFF0E6FF);
}

ThemeData buildAppTheme(AppTheme theme) {
  final isDark = theme == AppTheme.dark || theme == AppTheme.neon;
  final scheme = isDark ? _darkScheme() : _lightScheme();
  return ThemeData(
    useMaterial3: true,
    brightness: isDark ? Brightness.dark : Brightness.light,
    scaffoldBackgroundColor: isDark ? AppColors.darkBackground : AppColors.ivory,
    colorScheme: scheme,
    cardTheme: CardThemeData(
      color: isDark ? const Color(0xFF1E2A49) : AppColors.keyWhite,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(19), side: BorderSide(color: AppColors.cardBorder)),
      margin: const EdgeInsets.symmetric(vertical: 8),
    ),
    elevatedButtonTheme: ElevatedButtonThemeData(
      style: ElevatedButton.styleFrom(
        backgroundColor: AppColors.emerald,
        foregroundColor: Colors.white,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 14),
      ),
    ),
    textTheme: _textTheme(isDark),
  );
}

TextTheme _textTheme(bool isDark) {
  final base = isDark ? ThemeData.dark().textTheme : ThemeData.light().textTheme;
  return base.apply(
    bodyColor: isDark ? AppColors.darkText : AppColors.keyText,
    displayColor: isDark ? AppColors.darkText : AppColors.keyText,
  );
}

ColorScheme _lightScheme() {
  return ColorScheme.fromSeed(
    seedColor: AppColors.emerald,
    primary: AppColors.emerald,
    onPrimary: Colors.white,
    secondary: AppColors.gold,
    surface: AppColors.ivory,
    onSurface: AppColors.keyText,
  );
}

ColorScheme _darkScheme() {
  return ColorScheme.fromSeed(
    seedColor: AppColors.brightEmerald,
    primary: AppColors.brightEmerald,
    onPrimary: Colors.white,
    secondary: AppColors.lightGold,
    surface: AppColors.darkBackground,
    onSurface: AppColors.darkText,
  );
}

/// The keyboard toolbar colours follow the same three themes.
class KeyboardThemeColors {
  KeyboardThemeColors(this.theme);

  final AppTheme theme;

  bool get isDark => theme != AppTheme.emeraldLight;

  Color get background => isDark ? AppColors.darkBackground : AppColors.gradientTop;
  Color get key => isDark ? AppColors.darkKey : AppColors.keyWhite;
  Color get text => isDark ? AppColors.darkText : AppColors.keyText;
  Color get suggestion => isDark ? const Color(0xFF7FE0C4) : AppColors.emerald;
  Color get cardBorder => isDark ? const Color(0xFF37456E) : AppColors.cardBorder;

  LinearGradient get aiGradient => const LinearGradient(
        colors: [AppColors.emerald, AppColors.gold],
      );
}
