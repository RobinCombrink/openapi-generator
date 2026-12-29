# Tests of dart-nextgen

These tests run the packages in `../dart-nextgen` and `../dart-nextgen-dio` against a local server.

- `test/`: what a package sends, reads and throws. The same tests run through `package:http` and through Dio.
- `refused/`: code a package must not let compile. Each `// refused:` names the analyzer's code for the next line.
- `clients/http`, `clients/dio`: what one client alone does, and the recipes in the generated README.
- `browser/`: what differs in a browser, compiled to JavaScript and to WebAssembly.

The package depends on the `package:http` samples and `clients/http`. Through Dio, the same tests run with those dependencies overridden by the `dart-nextgen-dio` samples and `clients/dio`, as `.github/workflows/samples-dart-nextgen.yaml` does.

The tests need Dart 3.8 or later, and Chrome for `browser/`.
