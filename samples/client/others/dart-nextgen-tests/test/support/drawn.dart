import 'dart:math';

import 'package:test/test.dart';

const _characters = [
  ...['a', 'Z', '7', ' ', '/', '?', '#', '%', '&', '=', '+', ';', ':', '@'],
  ...['.', ',', '"', "'", r'\', '[', ']', '{', '}', '|', '~', 'é', '日', '👍'],
];

List<String> drawnTexts(int count) {
  final seed = Random().nextInt(1 << 32);
  printOnFailure('seed $seed');
  final random = Random(seed);
  return [
    for (var text = 0; text < count; text++)
      [
        for (var length = 1 + random.nextInt(8); length > 0; length--)
          _characters[random.nextInt(_characters.length)],
      ].join(),
  ];
}
