# security

A Dart client for version 1.0.0 of the API, written by
[OpenAPI Generator](https://openapi-generator.tech) 7.30.0-SNAPSHOT.

It needs Dart 3.8 or later and no build step.

## Install

```yaml
dependencies:
  security:
    git: https://github.com/GIT_USER_ID/GIT_REPO_ID.git
```

## Use

```dart
import 'package:dio/dio.dart';
import 'package:security/security.dart';

Future<void> main() async {
  final httpClient = Dio();
  final client = ApiClient(Uri.parse('https://api.example.com'), httpClient);
  final api = AdminApi(client, AdminToken(() => 'credential'));

  await api.getAdmin();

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
[AdminApi](doc/AdminApi.md) | `getAdmin` | `GET /admin`
[CertifiedApi](doc/CertifiedApi.md) | `getCertified` | `GET /certified`
[EitherApi](doc/EitherApi.md) | `getEither` | `GET /either`
[HealthApi](doc/HealthApi.md) | `getHealth` | `GET /health`
[KeyedApi](doc/KeyedApi.md) | `getKeyed` | `GET /keyed`
[NotesApi](doc/NotesApi.md) | `readNotes` | `GET /notes`
[NotesApi](doc/NotesApi.md) | `writeNotes` | `POST /notes`
[OpenApi](doc/OpenApi.md) | `getOpen` | `GET /open`
[PairedApi](doc/PairedApi.md) | `getPaired` | `GET /paired`
[QueryApi](doc/QueryApi.md) | `getQuery` | `GET /query`
[SessionApi](doc/SessionApi.md) | `getSession` | `GET /session`
[SignedApi](doc/SignedApi.md) | `postSigned` | `POST /signed`
[UserApi](doc/UserApi.md) | `getFeed` | `GET /feed`
[UserApi](doc/UserApi.md) | `login` | `POST /login`
[UserApi](doc/UserApi.md) | `logout` | `POST /logout`

## Models

