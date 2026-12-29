import 'dart:io';

import 'package:test/test.dart';

void main() {
  test('The recipes tested here are the ones in the README', () {
    // given
    final recipes = File('test/recipes.dart').readAsStringSync();
    final readme = File(
      '../../../dart-nextgen-dio/multipart/README.md',
    ).readAsStringSync();

    // when
    final shown = RegExp(
      r'```dart\n(.*?)```',
      dotAll: true,
    ).allMatches(readme.split('## Recipes')[1]).map((match) => match[1]);

    // then
    expect(shown, isNotEmpty);
    expect(shown, everyElement(predicate(recipes.contains)));
  });
}
