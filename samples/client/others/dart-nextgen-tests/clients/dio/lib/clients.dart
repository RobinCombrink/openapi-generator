import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:test/test.dart';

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

String textIn(Response<Object?> response) => switch (response.data) {
  final List<int> bytes => utf8.decode(bytes),
  final other => '$other',
};
