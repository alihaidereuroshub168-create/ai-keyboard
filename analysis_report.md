# Corrected recheck report

Device unavailable during this recheck (adb reports no attached devices). Code was re-checked in `android/app/src/main/kotlin/com/hamza/ai_keyboard/ime/KeyboardScreen.kt`.

| Item | Old verdict | New verdict | screenshot file |
|---|---|---|---|
| Grammar correction + rewriting (✍️ Improve) | E1/E3: not implemented | NOT VERIFIED | N/A (device unavailable) |
| Tone options (Friendly / Professional / Formal) | E4: partial, not verified | NOT VERIFIED | N/A (device unavailable) |
| Smart Replies (💬 Reply) | F1: partial (3 local reply options) | NOT VERIFIED | N/A (device unavailable) |
| Mixed-language + fluent sentence translation (Translate + Jawab selector) | B6/B8: not implemented | NOT VERIFIED | N/A (device unavailable) |
| Urdu → English (Translate, Jawab = English) | B4: not verified | NOT VERIFIED | N/A (device unavailable) |
| TTS Urdu (🔊 Suno) | C2: not verified | NOT VERIFIED (MANUAL) | N/A (no audio evidence) |
| Autocorrect "teh" → "the" on space | A5: partial | PASS | qa_shots2/c1_before_space.png; qa_shots2/c2_after_space.png |
| Auto-detect Roman Urdu label switch | A3/B1: partial | PASS | qa_shots2/e1_after_taps.png |
| Clipboard panel opens with history | G1: implemented | PASS | qa_shots/41_t6_clipboard_panel.png |
| Emoji search "dil" shows hearts | A7: partial | PASS | qa_shots/38_t5_after_dil.png |

Genuinely still missing:
- Device test: type "mera snaam Hamza hai kal office jana hai" → ✍️ Improve → screenshot the corrected result.
- Device test: same text with Tone Friendly / Professional / Formal → screenshot each, they must differ.
- Device test: type a message like "bhai kal meeting kitne baje hai" → 💬 Reply → screenshot 3 AI reply cards, tap one → it inserts.
- Device test: type "bhai kal meeting hai please time par ana, documents bhi le ana" → ✨ AI Translate with Jawab = English → screenshot fluent English result; then Jawab = اردو → screenshot Urdu result; then English sentence → Jawab = Roman → screenshot Roman result.
- Device test: type an Urdu-script sentence → ✨ AI Translate with Jawab = English → screenshot result.
- Device test: type Urdu-script text → 🔊 Suno (speech confirmation; adb cannot capture audio).
- Swipe-mode device tests: h-e-l-o → hello; mid-swipe trail; hold Backspace repeat.
- Backend defects: psycopg missing in `backend/requirements.txt`; APP_TOKEN hardcoded in `AiClient.kt`; empty prompt gives HTTP 422.
