import 'package:clients/clients.dart';
import 'package:directions/directions.dart';
import 'package:test/test.dart';

import 'support/server.dart';

void main() {
  test('An answer without its write-only field is read', () async {
    // given
    final server = await TestServer.answering(
      json(200, {'id': '7', 'name': 'Ada'}),
    );
    final users = UsersApi(ApiClient(server.uri, newHttpClient()));

    // when
    final User user = await users.addUser(
      const UserRequest(name: 'Ada', password: 'secret'),
    );

    // then
    expect(user.id, '7');
    expect(server.only.json, {'name': 'Ada', 'password': 'secret'});
  });

  test('An answer turns into a request with what it cannot hold', () {
    // given
    const user = User(id: '7', name: 'Ada', language: 'nb');

    // when
    final UserRequest request = user.toRequest(password: 'secret');

    // then
    expect(
      request,
      const UserRequest(name: 'Ada', password: 'secret', language: 'nb'),
    );
  });

  test('A default is read where the answer leaves the field out', () {
    // given
    const json = {'id': '7', 'name': 'Ada'};

    // when
    final String language = User.fromJson(json).language;

    // then
    expect(language, 'en');
  });

  test('A field left out stays left out when another changes', () {
    // given
    final user = User.fromJson(const {'id': '7', 'name': 'Ada'});

    // when
    final json = user.copyWith(name: 'Eva').toJson();

    // then
    expect(json, {'id': '7', 'name': 'Eva'});
  });

  test('A default that may be null on purpose stays nullable', () {
    // given
    const json = {'id': '7', 'name': 'Ada'};

    // when
    final String? nickname = User.fromJson(json).nickname;

    // then
    expect(nickname, isNull);
  });
}
