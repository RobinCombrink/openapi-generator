import 'dart:io';

import 'package:test/test.dart';

final _marker = RegExp(r'// refused: (\w+)');

Set<String> _expectedIn(File file) => {
  for (final (index, line) in file.readAsLinesSync().indexed)
    if (_marker.firstMatch(line) case final match?)
      '${file.uri.pathSegments.last}:${index + 2} ${match[1]}',
};

String _found(String line) {
  final [_, _, code, path, number, ...] = line.split('|');
  return '${Uri.file(path).pathSegments.last}:$number ${code.toLowerCase()}';
}

void main() {
  test(
    'Code a package does not allow is refused, and nothing else is',
    () async {
      // given
      final files = [
        for (final entry in Directory('refused').listSync())
          if (entry is File && entry.path.endsWith('.dart')) entry,
      ];
      final expected = files.expand(_expectedIn).toSet();

      // when
      final result = await Process.run(Platform.resolvedExecutable, [
        'analyze',
        '--format=machine',
        'refused',
      ]);
      final found = [
        for (final line in '${result.stdout}${result.stderr}'.split('\n'))
          if (line.contains('|')) _found(line),
      ];

      // then
      expect(expected, isNotEmpty);
      expect(found.toSet(), expected);
    },
    timeout: const Timeout(Duration(minutes: 2)),
  );
}
