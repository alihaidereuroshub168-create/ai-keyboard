import 'package:flutter_test/flutter_test.dart';
import 'package:ai_keyboard/main.dart';

void main() {
  testWidgets('App starts', (WidgetTester tester) async {
    await tester.pumpWidget(const AiKeyboardApp());
    expect(find.byType(AiKeyboardApp), findsOneWidget);
  });
}
