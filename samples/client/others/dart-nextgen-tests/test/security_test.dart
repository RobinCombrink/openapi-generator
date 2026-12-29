import 'dart:async';
import 'dart:convert';

import 'package:clients/clients.dart';
import 'package:security/security.dart';
import 'package:test/test.dart';

import 'support/server.dart';

final class NotPaired implements Exception {}

void main() {
  late TestServer server;
  late ApiClient client;

  setUp(() async {
    server = await TestServer.answering(empty());
    client = ApiClient(server.uri, newHttpClient());
  });

  test('An API key goes in the header the document names', () async {
    // given
    final api = KeyedApi(client, AppKey(() => 'k'));

    // when
    await api.getKeyed();

    // then
    expect(server.only.headers['x-app-key'], 'k');
  });

  test('An API key goes in the query the document names', () async {
    // given
    final api = QueryApi(client, QueryKey(() => 'a b'));

    // when
    await api.getQuery();

    // then
    expect(server.only.target, '/query?key=a%20b');
  });

  test(
    'A cookie credential shares one header with a cookie parameter',
    () async {
      // given
      final api = SessionApi(client, Session(() => 'abc'));

      // when
      await api.getSession(theme: 'dark');

      // then
      expect(server.only.headers['cookie'], 'session=abc; theme=dark');
    },
  );

  test('A credential is read again for every request', () async {
    // given
    var token = 'old';
    final api = AdminApi(client, AdminToken(() => token));

    // when
    await api.getAdmin();
    token = 'new';
    await api.getAdmin();

    // then
    expect(
      [for (final request in server.requests) request.headers['authorization']],
      ['Bearer old', 'Bearer new'],
    );
  });

  test('Either alternative is accepted', () async {
    // given
    final admin = AdminToken.addedByHttpClient();
    final basic = BasicAuth(() => (username: 'ada', password: 'secret'));
    final apis = [
      EitherApi(client, admin, UserToken(() => 'u')),
      EitherApi(client, admin, basic),
    ];

    // when
    for (final api in apis) {
      await api.getEither();
    }

    // then
    expect(
      [for (final request in server.requests) request.headers['authorization']],
      ['Bearer u', 'Basic ${base64.encode(utf8.encode('ada:secret'))}'],
    );
  });

  test('Credentials that belong together are all sent', () async {
    // given
    final api = PairedApi(
      client,
      AppKeyAndQueryKeyAndSession(
        AppKey(() => 'k'),
        QueryKey(() => 'q'),
        Session(() => 's'),
      ),
    );

    // when
    await api.getPaired();

    // then
    expect(
      (
        server.only.headers['x-app-key'],
        server.only.target,
        server.only.headers['cookie'],
      ),
      ('k', '/paired?key=q', 'session=s'),
    );
  });

  test('Credentials that belong together are read at once', () async {
    // given
    final asked = <String>[];
    final answer = Completer<String>();
    Future<String> read(String name) {
      asked.add(name);
      return answer.future;
    }

    final api = PairedApi(
      client,
      AppKeyAndQueryKeyAndSession(
        AppKey(() => read('key')),
        QueryKey(() => read('query')),
        Session(() => read('session')),
      ),
    );

    // when
    final call = api.getPaired();
    await pumpEventQueue();
    final askedBeforeAnAnswer = [...asked];
    answer.complete('t');
    await call;

    // then
    expect(askedBeforeAnAnswer, ['key', 'query', 'session']);
  });

  test('The credentials of one request are read at once', () async {
    // given
    final asked = <String>[];
    final answer = Completer<String>();
    Future<String> read(String name) {
      asked.add(name);
      return answer.future;
    }

    final api = EitherApi(
      client,
      AdminToken(() => read('admin')),
      UserToken(() => read('user')),
    );

    // when
    final call = api.getEither();
    await pumpEventQueue();
    final askedBeforeAnAnswer = [...asked];
    answer.complete('t');
    await call;

    // then
    expect(askedBeforeAnAnswer, ['admin', 'user']);
  });

  test(
    'A public operation is sent without the token its class holds',
    () async {
      // given
      final api = UserApi(client, UserToken(() => 'u'));

      // when
      await api.login();

      // then
      expect(server.only.headers, isNot(contains('authorization')));
    },
  );

  test('A sign-in needs no credential', () async {
    // given
    final api = AnonymousUserApi(client);

    // when
    await api.login();

    // then
    expect(server.only.target, '/login');
  });

  test(
    'A feed that allows a credential has one only where it is held',
    () async {
      // given
      final AnonymousUserApi anonymous = AnonymousUserApi(client);
      final AnonymousUserApi signedIn = UserApi(client, UserToken(() => 'u'));

      // when
      await anonymous.getFeed();
      await signedIn.getFeed();

      // then
      expect(
        [
          for (final request in server.requests)
            request.headers['authorization'],
        ],
        [null, 'Bearer u'],
      );
    },
  );

  test('A tag that only allows a credential takes it as optional', () async {
    // given
    final without = OpenApi(client);
    final with_ = OpenApi(client, UserToken(() => 'u'));

    // when
    await without.getOpen();
    await with_.getOpen();

    // then
    expect(
      [for (final request in server.requests) request.headers['authorization']],
      [null, 'Bearer u'],
    );
  });

  test('A callback is given the scopes the operation needs', () async {
    // given
    final asked = <List<String>>[];
    final api = NotesApi(
      client,
      Oauth((scopes) {
        asked.add(scopes);
        return 't';
      }),
    );

    // when
    await api.readNotes();
    await api.writeNotes();

    // then
    expect(asked, [
      ['read'],
      ['write'],
    ]);
  });

  test(
    'A callback without a credential stops the call with its own exception',
    () async {
      // given
      final api = AdminApi(client, AdminToken(() => throw NotPaired()));

      // when
      final call = api.getAdmin();

      // then
      await expectLater(call, throwsA(isA<NotPaired>()));
      expect(server.requests, isEmpty);
    },
  );

  test('A credential added by the HTTP client is left to it', () async {
    // given
    final own = ApiClient(server.uri, clientAdding('authorization', 'Mine 1'));
    final api = AdminApi(own, AdminToken.addedByHttpClient());

    // when
    await api.getAdmin();

    // then
    expect(server.only.headers['authorization'], 'Mine 1');
  });

  test('A client certificate changes nothing in the request', () async {
    // given
    final api = CertifiedApi(client, Certificate.addedByHttpClient());

    // when
    await api.getCertified();

    // then
    expect(server.only.headers, isNot(contains('authorization')));
  });

  test("A signer's header is on the request", () async {
    // given
    final api = SignedApi(
      client,
      Signature((request) {
        request.headers['x-signed'] = 'POST';
      }),
    );

    // when
    await api.postSigned([1, 2]);

    // then
    expect(server.only.headers['x-signed'], 'POST');
    expect(server.only.json, [1, 2]);
  });
}
