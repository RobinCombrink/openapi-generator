import 'dart:io';
import 'dart:isolate';

import 'package:test/test.dart';

final _example = RegExp(r'## Use\n\n```dart\n(.*?)```', dotAll: true);

Future<String?> _exampleOf(String name) async {
  final library = await Isolate.resolvePackageUri(
    Uri.parse('package:$name/$name.dart'),
  );
  if (library == null) {
    return null;
  }
  final readme = File.fromUri(library.resolve('../README.md'));
  final text = readme.readAsLinesSync().join('\n');
  return _example.firstMatch(text)?.group(1);
}

void main() {
  test(
    'The first example of every README is code its package allows',
    () async {
      // given
      final names = [
        for (final entry in Directory('../dart-nextgen').listSync())
          if (entry is Directory)
            entry.uri.pathSegments
                .lastWhere((segment) => segment.isNotEmpty)
                .replaceAll('-', '_'),
      ];
      final folder = Directory.current.createTempSync('readme_');
      addTearDown(() => folder.deleteSync(recursive: true));
      for (final name in names) {
        final example = await _exampleOf(name);
        expect(example, isNotNull, reason: 'the README of $name');
        File('${folder.path}/$name.dart').writeAsStringSync(example ?? '');
      }

      // when
      final result = await Process.run(Platform.resolvedExecutable, [
        'analyze',
        '--no-fatal-warnings',
        folder.path,
      ]);

      // then
      expect(names, isNotEmpty);
      expect(result.exitCode, 0, reason: '${result.stdout}');
    },
    timeout: const Timeout(Duration(minutes: 2)),
  );
}
