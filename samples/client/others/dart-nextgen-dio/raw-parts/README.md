# raw_parts

A Dart client for version 1.0.0 of the API, written by
[OpenAPI Generator](https://openapi-generator.tech) 7.30.0-SNAPSHOT.

It needs Dart 3.8 or later and no build step.

## Install

```yaml
dependencies:
  raw_parts:
    git: https://github.com/GIT_USER_ID/GIT_REPO_ID.git
```

## Use

```dart
import 'package:dio/dio.dart';
import 'package:raw_parts/raw_parts.dart';

Future<void> main() async {
  final httpClient = Dio();
  final client = ApiClient(Uri.parse('https://api.example.com'), httpClient);
  final api = RawApi(client, Odd.addedByHttpClient());

  await api.misplacedStyle();

  httpClient.close();
}
```

An operation gives its body, and `response` on the call gives the status and the
headers too. A documented failure throws the operation's own exception, whose
classes a `switch` covers. Every one of them is an `ApiException`.

Dio drops an answer whose JSON it cannot decode, so that failure is an
`UndecodableBodyException` with `statusCode` 0, no headers and no text.

## Recipes

### Retry

```dart
final class RetryOnce extends Interceptor {
  RetryOnce(this._dio);

  final Dio _dio;

  @override
  Future<void> onError(
    DioException exception,
    ErrorInterceptorHandler handler,
  ) async {
    final options = exception.requestOptions;
    final isBusy = exception.response?.statusCode == 503;
    if (!isBusy || options.extra['isRetried'] == true) {
      return handler.next(exception);
    }
    options.extra['isRetried'] = true;
    try {
      handler.resolve(await _dio.fetch<dynamic>(options));
    } on DioException catch (again) {
      handler.next(again);
    }
  }
}
```

A file or a form can be read once only, so give `fetch` a copy of a
`FormData` with its `clone`.

### Do not follow redirects

An HTTP client usually follows a redirect unseen, and may send a key along to
another host.

```dart
Dio withoutRedirects() => Dio(BaseOptions(followRedirects: false));
```

### Read what only the HTTP client knows

`rawResponse` is the client's own answer, on a success and on an
`ApiException` alike. This reads the address a followed redirect ended at.

```dart
Future<Uri> addressAnswering(ApiCall<Object?> call) async =>
    (await call.response).rawResponse.realUri;
```

### Refresh a credential after `401`

A credential's callback is read for every request, so the next request has the
new token. This sends the refused one again too, and calls made at once share
one refresh. The refresh must go through a client of its own: sent through the
client it refreshes, a refused refresh would wait for itself.

```dart
final class Session {
  Session(this.token, this._refresh);

  String token;
  final Future<String> Function() _refresh;
  Future<void>? _refreshing;

  Future<void> refresh() => _refreshing ??= _renew();

  Future<void> _renew() async {
    try {
      token = await _refresh();
    } finally {
      _refreshing = null;
    }
  }
}
```

```dart
final class RefreshOnce extends Interceptor {
  RefreshOnce(this._dio, this._session);

  final Dio _dio;
  final Session _session;

  @override
  Future<void> onError(
    DioException exception,
    ErrorInterceptorHandler handler,
  ) async {
    final options = exception.requestOptions;
    final isRefused = exception.response?.statusCode == 401;
    if (!isRefused || options.extra['isRefreshed'] == true) {
      return handler.next(exception);
    }
    options.extra['isRefreshed'] = true;
    try {
      await _session.refresh();
      options.headers['authorization'] = 'Bearer ${_session.token}';
      handler.resolve(await _dio.fetch<dynamic>(options));
    } on DioException catch (again) {
      handler.next(again);
    }
  }
}
```

### Show the progress of an upload

This counts what is read from the file, slightly ahead of what has arrived.

```dart
UploadFile counted(UploadFile file, void Function(int sent) onSent) {
  Stream<List<int>> open() {
    var sent = 0;
    return file.open().map((bytes) {
      onSent(sent += bytes.length);
      return bytes;
    });
  }

  return UploadFile(
    open,
    file.length,
    filename: file.filename,
    contentType: file.contentType,
  );
}
```

## In a browser

- A whole number beyond 2^53 is rounded where an app is compiled to JavaScript.
- An answer's header is missing unless the server lists it in
  `Access-Control-Expose-Headers`.
- A cookie set by code is ignored.
- A file is held in memory while it is sent.

## Operations

Class | Method | Request
--- | --- | ---
[RawApi](doc/RawApi.md) | `misplacedStyle` | `GET /misplaced-style`
[RawApi](doc/RawApi.md) | `noBrackets` | `GET /no-brackets`
[RawApi](doc/RawApi.md) | `readEvents` | `GET /events`
[RawApi](doc/RawApi.md) | `readOdd` | `GET /odd`
[RawApi](doc/RawApi.md) | `sendMixed` | `POST /mixed`
[RawApi](doc/RawApi.md) | `sendParts` | `POST /parts`
[RawApi](doc/RawApi.md) | `sendText` | `POST /text`
[RawApi](doc/RawApi.md) | `sendXml` | `POST /xml`
[RawApi](doc/RawApi.md) | `sendYaml` | `POST /yaml`
[RawApi](doc/RawApi.md) | `singleValue` | `GET /single-value`
[RawApi](doc/RawApi.md) | `undefinedStyle` | `GET /undefined-style`
[RawApi](doc/RawApi.md) | `xmlParameter` | `GET /content`

## Models

- [Leaf](doc/Leaf.md)
- [SendPartsRequest](doc/SendPartsRequest.md)
