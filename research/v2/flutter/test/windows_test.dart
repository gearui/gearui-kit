import 'dart:io';
import 'dart:ui' show DisplayFeature, DisplayFeatureState, DisplayFeatureType;

import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

class Study extends StatelessWidget {
  const Study(this.draft, this.focus, {super.key});
  final TextEditingController draft;
  final FocusNode focus;

  @override
  Widget build(BuildContext context) {
    final rtl = Directionality.of(context) == TextDirection.rtl;
    final hinges = MediaQuery.displayFeaturesOf(context)
        .where((f) => f.type == DisplayFeatureType.hinge);
    return LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth;
        final gap = hinges.isEmpty
            ? Rect.fromLTWH(rtl ? width - 320 : 320, 0, 0, 0)
            : hinges.single.bounds;
        final left = Rect.fromLTWH(0, 0, gap.left, 64);
        final right = Rect.fromLTWH(gap.right, 0, width - gap.right, 64);
        final list = rtl ? right : left;
        var detail = rtl ? left : right;
        final split = list.width >= 320 && detail.width >= 400;
        if (!split) {
          if (hinges.isEmpty) {
            detail = Rect.fromLTWH(0, 0, width, 64);
          } else if (list.width > detail.width) {
            detail = list;
          }
        }
        return Stack(
          children: [
            if (split)
              Positioned.fromRect(
                rect: list,
                child: const Text('Conversations'),
              ),
            Positioned.fromRect(
              key: const ValueKey('editor'),
              rect: detail,
              child: EditableText(
                controller: draft,
                focusNode: focus,
                style: const TextStyle(fontSize: 16),
                cursorColor: const Color(0xff000000),
                backgroundCursorColor: const Color(0xffffffff),
              ),
            ),
          ],
        );
      },
    );
  }
}

void main() {
  testWidgets('resize a selected conversation without losing the draft', (
    tester,
  ) async {
    final view = tester.view;
    addTearDown(view.resetPhysicalSize);
    addTearDown(view.resetDevicePixelRatio);
    view.devicePixelRatio = 1;
    final focus = FocusNode();
    addTearDown(focus.dispose);
    final draft = TextEditingController();
    addTearDown(draft.dispose);
    final rows = File('../cases.csv').readAsLinesSync().skip(1);
    expect(rows, isNotEmpty);
    var first = true;
    for (final row in [...rows, rows.first]) {
      final v = row.split(',').skip(1).map(double.parse).toList();
      view.physicalSize = Size(v[0], 800);
      final data = MediaQueryData.fromView(view).copyWith(
        displayFeatures: [
          if (v[1] >= 0)
            DisplayFeature(
              bounds: Rect.fromLTRB(v[1], 0, v[2], 800),
              type: DisplayFeatureType.hinge,
              state: DisplayFeatureState.postureFlat,
            ),
        ],
      );
      await tester.pumpWidget(
        WidgetsApp(
          color: const Color(0xffffffff),
          builder: (context, child) => MediaQuery(
            data: data,
            child: Directionality(
              textDirection: v[3] == 1 ? TextDirection.rtl : TextDirection.ltr,
              child: Study(draft, focus),
            ),
          ),
        ),
      );
      final list = find.text('Conversations');
      if (v[4] < 0) {
        expect(list, findsNothing, reason: row);
      } else {
        expect(
          tester.getRect(list),
          Rect.fromLTWH(v[4], 0, v[5], 64),
          reason: row,
        );
      }
      final editor = find.byType(EditableText);
      expect(
        tester.getRect(editor),
        Rect.fromLTWH(v[6], 0, v[7], 64),
        reason: row,
      );
      if (first) {
        first = false;
        await tester.enterText(editor, 'draft');
      }
      expect(find.text('draft'), findsOneWidget, reason: row);
    }
  });
}
