import 'package:binary/binary.dart' as binary;
import 'package:clients/clients.dart';
import 'package:dio/dio.dart';
import 'package:operations/operations.dart';
import 'package:test/test.dart';

import '../../../test/support/server.dart';

final class NotSignedIn implements Exception {}

void main() {
  test('An interceptor sees JSON that is decoded already', () async {
    // given
    final server = await TestServer.answering(json(200, {'name': 'fern'}));
    final seen = <Object?>[];
    final client = newHttpClient()
      ..interceptors.add(
        InterceptorsWrapper(
          onResponse: (response, handler) {
            seen.add(response.data);
            handler.next(response);
          },
        ),
      );

    // when
    await PlantsApi(ApiClient(server.uri, client)).getPlant('fern');

    // then
    expect(seen, [
      {'name': 'fern'},
    ]);
  });

  for (final (name, data) in [
    ('bytes', [65, 66]),
    ('text', 'AB'),
  ]) {
    test('A download an interceptor answers in $name has that body', () async {
      // given
      final client = newHttpClient()
        ..interceptors.add(
          InterceptorsWrapper(
            onRequest: (options, handler) => handler.resolve(
              Response<Object?>(
                requestOptions: options,
                statusCode: 200,
                data: data,
              ),
            ),
          ),
        );
      final files = binary.FilesApi(
        binary.ApiClient(Uri.parse('http://localhost'), client),
      );

      // when
      final bytes = await files.getReport();

      // then
      expect(bytes, [65, 66]);
    });
  }

  test("An interceptor's own exception is held by a DioException", () async {
    // given
    final server = await TestServer.answering(empty());
    final client = newHttpClient()
      ..interceptors.add(
        InterceptorsWrapper(onRequest: (_, _) => throw NotSignedIn()),
      );

    // when
    final call = PlantsApi(ApiClient(server.uri, client)).deletePlant('fern');

    // then
    await expectLater(
      call,
      throwsA(
        isA<DioException>().having(
          (exception) => exception.error,
          'error',
          isA<NotSignedIn>(),
        ),
      ),
    );
    expect(server.requests, isEmpty);
  });
}
