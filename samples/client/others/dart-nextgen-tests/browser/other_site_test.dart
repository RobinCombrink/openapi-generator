@TestOn('browser')
library;

import 'package:async/async.dart';
import 'package:clients/browser.dart';
import 'package:clients/clients.dart';
import 'package:security/security.dart';
import 'package:test/test.dart';

void main() {
  late StreamQueue<Object?> server;
  late Uri otherSite;

  setUp(() async {
    server = StreamQueue(spawnHybridUri('other_site_server.dart').stream);
    otherSite = Uri.parse('${await server.next}');
  });

  test(
    'A session cookie the browser holds reaches another site when credentials are sent',
    () async {
      // given
      final client = clientSendingCredentials();
      await SessionApi(
        ApiClient(otherSite.resolve('/sign-in'), client),
        const Session.addedByHttpClient(),
      ).getSession();
      await server.next;

      // when
      await SessionApi(
        ApiClient(otherSite, client),
        const Session.addedByHttpClient(),
      ).getSession();

      // then
      expect(await server.next, 'session=s1');
    },
  );

  test(
    'A session cookie the browser holds stays home when credentials are not sent',
    () async {
      // given
      await SessionApi(
        ApiClient(otherSite.resolve('/sign-in'), clientSendingCredentials()),
        const Session.addedByHttpClient(),
      ).getSession();
      await server.next;

      // when
      await SessionApi(
        ApiClient(otherSite, newHttpClient()),
        const Session.addedByHttpClient(),
      ).getSession();

      // then
      expect(await server.next, isNull);
    },
  );
}
