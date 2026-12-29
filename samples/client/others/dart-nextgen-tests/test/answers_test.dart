import 'package:clients/clients.dart';
import 'package:raw_parts/raw_parts.dart' as raw;
import 'package:response_headers/response_headers.dart';
import 'package:test/test.dart';
import 'package:webhooks/webhooks.dart' as webhooks;

import 'support/server.dart';

void main() {
  Future<UsersApi> usersAnswering(Answer answer) async {
    final server = await TestServer.answering(answer);
    return UsersApi(ApiClient(server.uri, newHttpClient()));
  }

  test('A described header is a getter of its type', () async {
    // given
    final users = await usersAnswering(
      json(200, {'uuid': 'u'}, headers: {'x-ratelimit-remaining': '7'}),
    );

    // when
    final headers = (await users.getUser('u').response).headers;

    // then
    final int? remaining = headers.xRateLimitRemaining;
    expect(remaining, 7);
    expect(headers.eTag, isNull);
  });

  test('A header of another type than described is null', () async {
    // given
    final users = await usersAnswering(
      json(429, {'uuid': 'u'}, headers: {'retry-after': 'Sat, 26 Dec 2026'}),
    );

    // when
    final call = users.getUser('u');

    // then
    await expectLater(
      call,
      throwsA(
        isA<GetUserTooManyRequests>()
            .having((failure) => failure.headers.retryAfter, 'retryAfter', null)
            .having((failure) => failure.body.uuid, 'uuid', 'u'),
      ),
    );
  });

  test('A header the document does not know is text by its name', () async {
    // given
    final users = await usersAnswering(
      json(200, {'uuid': 'u'}, headers: {'x-new': 'yes'}),
    );

    // when
    final headers = (await users.getUser('u').response).headers;

    // then
    expect(headers['x-new'], 'yes');
  });

  test('What a webhook sends is a class', () {
    // given
    const json = {'order': 'o', 'total': 3};

    // when
    final paid = webhooks.OrderPaid.fromJson(json);

    // then
    expect((paid.order, paid.total), ('o', 3));
  });

  test('A raw part of a schema is written as it was read', () {
    // given
    const json = {
      'name': 'leaf',
      'next': {
        'name': 'other',
        'next': [1],
      },
    };

    // when
    final leaf = raw.Leaf.fromJson(json);

    // then
    expect(leaf.toJson(), json);
  });

  test('A raw answer is the JSON as it stands', () async {
    // given
    final server = await TestServer.answering(json(200, [1, 'two']));
    final api = raw.RawApi(
      raw.ApiClient(server.uri, newHttpClient()),
      raw.Odd.addedByHttpClient(),
    );

    // when
    final Object? answer = await api.readMissing();

    // then
    expect(answer, [1, 'two']);
  });

  test('A raw parameter is sent as given', () async {
    // given
    final server = await TestServer.answering(empty());
    final api = raw.AnonymousRawApi(raw.ApiClient(server.uri, newHttpClient()));

    // when
    await api.undefinedStyle(list: 'a b');

    // then
    expect(server.only.query, 'list=a b');
  });
}
