import 'dart:async';

import 'package:clients/clients.dart';
import 'package:dio/dio.dart';
import 'package:failures/failures.dart' as failures;
import 'package:multipart/multipart.dart';
import 'package:security/security.dart' as security;
import 'package:test/test.dart';

import '../../../test/support/server.dart';
import 'recipes.dart';

Dio _retrying() {
  final client = newHttpClient();
  return client..interceptors.add(RetryOnce(client));
}

Dio _refreshing(Session session) {
  final client = newHttpClient();
  return client..interceptors.add(RefreshOnce(client, session));
}

void main() {
  test('A retrying client sends a refused request again', () async {
    // given
    final server = await TestServer.answering(inTurn([empty(503), empty()]));
    final client = security.ApiClient(server.uri, _retrying());

    // when
    await security.HealthApi(client).getHealth();

    // then
    expect(server.requests, hasLength(2));
  });

  test(
    'A retrying client sends a request that failed otherwise once',
    () async {
      // given
      final server = await TestServer.answering(empty(500));
      final client = security.ApiClient(server.uri, _retrying());

      // when
      final call = security.HealthApi(client).getHealth();

      // then
      await expectLater(call, throwsA(isA<security.ApiException>()));
      expect(server.requests, hasLength(1));
    },
  );

  test('A retrying client gives up where its second try is refused', () async {
    // given
    final server = await TestServer.answering(empty(503));
    final client = security.ApiClient(server.uri, _retrying());

    // when
    final call = security.HealthApi(client).getHealth();

    // then
    await expectLater(call, throwsA(isA<security.ApiException>()));
    expect(server.requests, hasLength(2));
  });

  test('A client that does not follow redirects hands them over', () async {
    // given
    final server = await TestServer.answering(
      (response) => response.redirect(Uri.parse('/beds/2'), status: 303),
    );
    final client = failures.ApiClient(server.uri, withoutRedirects());

    // when
    final call = failures.BedsApi(client).getLatest();

    // then
    await expectLater(call, throwsA(isA<failures.GetLatestSeeOther>()));
  });

  group('A client that refreshes its credential', () {
    late TestServer server;
    late Session session;
    late int refreshes;
    late security.ApiClient client;

    setUp(() async {
      refreshes = 0;
      server = await TestServer.answeringEach(
        (request) => request.headers['authorization'] == 'Bearer new'
            ? empty()
            : empty(401),
      );
      session = Session('old', () async {
        refreshes++;
        return 'new';
      });
      client = security.ApiClient(server.uri, _refreshing(session));
    });

    test('sends the refused request again with the new one', () async {
      // given
      final admin = security.AdminApi(
        client,
        security.AdminToken(() => session.token),
      );

      // when
      await admin.getAdmin();

      // then
      expect(
        [
          for (final request in server.requests)
            request.headers['authorization'],
        ],
        ['Bearer old', 'Bearer new'],
      );
    });

    test('sends its body again too', () async {
      // given
      final signed = security.SignedApi(
        client,
        security.Signature(
          (request) =>
              request.headers['authorization'] = 'Bearer ${session.token}',
        ),
      );

      // when
      await signed.postSigned([1, 2]);

      // then
      expect(server.requests.last.json, [1, 2]);
    });

    test('fails the call where the refresh is refused', () async {
      // given
      final refusing = await TestServer.answering(empty(401));
      final own = security.AdminApi(
        security.ApiClient(refusing.uri, newHttpClient()),
        security.AdminToken(() => 'old'),
      );
      final expired = Session('old', () async {
        await own.getAdmin();
        return 'new';
      });
      final admin = security.AdminApi(
        security.ApiClient(refusing.uri, _refreshing(expired)),
        security.AdminToken(() => expired.token),
      );

      // when
      final call = admin.getAdmin();

      // then
      await expectLater(call, throwsA(isA<Exception>()));
    });

    test('gives up where the new one is refused too', () async {
      // given
      final refusing = await TestServer.answering(empty(401));
      final admin = security.AdminApi(
        security.ApiClient(refusing.uri, _refreshing(session)),
        security.AdminToken(() => session.token),
      );

      // when
      final call = admin.getAdmin();

      // then
      await expectLater(call, throwsA(isA<security.ApiException>()));
      expect((refreshes, refusing.requests.length), (1, 2));
    });

    test('does not refresh for a request that failed otherwise', () async {
      // given
      final failing = await TestServer.answering(empty(500));
      final admin = security.AdminApi(
        security.ApiClient(failing.uri, _refreshing(session)),
        security.AdminToken(() => session.token),
      );

      // when
      final call = admin.getAdmin();

      // then
      await expectLater(call, throwsA(isA<security.ApiException>()));
      expect((refreshes, failing.requests.length), (0, 1));
    });
  });

  test('A session refreshes once for calls made at once', () async {
    // given
    var refreshes = 0;
    final renewed = Completer<String>();
    final session = Session('old', () {
      refreshes++;
      return renewed.future;
    });

    // when
    final calls = [for (var call = 0; call < 3; call++) session.refresh()];
    renewed.complete('new');
    await Future.wait(calls);

    // then
    expect((refreshes, session.token), (1, 'new'));
  });

  test('A session refreshes again once a refresh has ended', () async {
    // given
    var refreshes = 0;
    final session = Session('old', () async => 'new ${++refreshes}');

    // when
    await session.refresh();
    await session.refresh();

    // then
    expect(session.token, 'new 2');
  });

  test('A counted file reports what has been read of it', () async {
    // given
    final server = await TestServer.answering(empty());
    final photos = PhotosApi(ApiClient(server.uri, newHttpClient()));
    final counts = <int>[];
    final file = UploadFile(
      () => Stream.fromIterable([
        [1, 2],
        [3],
      ]),
      () async => 3,
    );

    // when
    await photos.addPhoto(AddPhotoRequest(photo: counted(file, counts.add)));

    // then
    expect(counts, [2, 3]);
  });

  test("A redirect's end is read from the client's own answer", () async {
    // given
    final server = await TestServer.answering(
      inTurn([
        (response) => response.redirect(Uri.parse('/moved'), status: 303),
        empty(),
      ]),
    );
    final photos = PhotosApi(ApiClient(server.uri, newHttpClient()));
    final file = UploadFile.bytes([1]);

    // when
    final address = await addressAnswering(
      photos.addPhoto(AddPhotoRequest(photo: file)),
    );

    // then
    expect(address.path, '/moved');
  });
}
