# Tests of dart-nextgen

These run the packages in `../dart-nextgen` and `../dart-nextgen-dio` against a local server.

- `test/`: what a package sends, reads and throws. The same tests run through `package:http` and through Dio.
- `refused/`: code a package must not let compile. Each `// refused:` names the analyzer's code for the next line.
- `clients/http`, `clients/dio`: what one client alone does, and the README's recipes.
- `browser/`: what differs in a browser, compiled to JavaScript and to WebAssembly.

With Dart 3.8 or later:

```sh
./check.sh packages   # analyses each generated package and runs its own tests
./check.sh behaviour  # test/, refused/ and clients/
./check.sh browser    # browser/, in Chrome
```

The generated packages change with `bin/generate-samples.sh bin/configs/dart-nextgen*.yaml`. Delete a sample's `test/` first: generation leaves existing tests as they are.
