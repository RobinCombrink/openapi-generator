import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:test/test.dart';

final class _Noticing implements HttpClientAdapter {
  _Noticing(this._adapter, this._onArriving);

  final HttpClientAdapter _adapter;
  final void Function() _onArriving;

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    final body = await _adapter.fetch(options, requestStream, cancelFuture);
    var isFirst = true;
    return body
      ..stream = body.stream.map((bytes) {
        if (isFirst) _onArriving();
        isFirst = false;
        return bytes;
      });
  }

  @override
  void close({bool force = false}) => _adapter.close(force: force);
}

Dio clientNoticing(void Function() onArriving) {
  final client = newHttpClient();
  return client
    ..httpClientAdapter = _Noticing(client.httpClientAdapter, onArriving);
}

Dio newHttpClient() {
  final client = Dio();
  addTearDown(client.close);
  return client;
}

Dio clientAdding(String name, String value) =>
    newHttpClient()..options.headers[name] = value;

Dio clientNotFollowingRedirects() =>
    newHttpClient()..options.followRedirects = false;

Dio clientRecording(List<Uri> sent) => newHttpClient()
  ..interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) {
        sent.add(options.uri);
        handler.resolve(Response(requestOptions: options, statusCode: 204));
      },
    ),
  );

final Matcher isAborted = isA<DioException>().having(
  (exception) => exception.type,
  'type',
  DioExceptionType.cancel,
);

final Matcher isUnreachable = isA<DioException>().having(
  (exception) => exception.type,
  'type',
  DioExceptionType.connectionError,
);

Uri? addressOf(Response<Object?> response) => response.realUri;
