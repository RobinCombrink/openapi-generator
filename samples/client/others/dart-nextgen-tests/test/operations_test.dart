import 'dart:async';

import 'package:clients/clients.dart';
import 'package:operations/operations.dart';
import 'package:test/test.dart';

import 'support/drawn.dart';
import 'support/server.dart';

final class FakePlants implements PlantsApi {
  @override
  ApiCall<Plant> getPlant(String id, {Future<void>? abortTrigger}) =>
      ApiCall.value(Plant(name: id), headers: {'etag': '"1"'});

  @override
  ApiCall<Plant> replacePlant(
    String id,
    Plant body, {
    Future<void>? abortTrigger,
  }) => ApiCall.value(body);

  @override
  ApiCall<void> deletePlant(String id, {Future<void>? abortTrigger}) =>
      ApiCall.value(null, statusCode: 204);
}

Future<String?> tagOf(PlantsApi plants) async =>
    (await plants.getPlant('fern').response).headers['etag'];

void main() {
  test('A call and its response share one request', () async {
    // given
    final server = await TestServer.answering(
      json(200, {'name': 'fern'}, headers: {'etag': '"1"'}),
    );
    final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

    // when
    final call = plants.getPlant('fern');
    final body = await call;
    final response = await call.response;

    // then
    expect(
      (body, response.body),
      (const Plant(name: 'fern'), const Plant(name: 'fern')),
    );
    expect(response.statusCode, 200);
    expect(response.headers['ETag'], '"1"');
    expect(server.requests, hasLength(1));
  });

  test("A fake's raw response has the status and headers given", () async {
    // given
    final call = ApiCall.value(null, statusCode: 202, headers: {'x-a': '1'});

    // when
    final response = await call.response;

    // then
    expect(response.rawResponse.statusCode, 202);
    expect(response.headers['X-A'], '1');
  });

  test('An operation goes through the client the app gives', () async {
    // given
    final server = await TestServer.answering(empty());
    final client = ApiClient(server.uri, clientAdding('x-app', 'garden'));

    // when
    await PlantsApi(client).deletePlant('fern');

    // then
    expect(server.only.headers['x-app'], 'garden');
  });

  test('A body is sent as JSON to the address and method described', () async {
    // given
    final server = await TestServer.answering(json(200, {'name': 'moss'}));
    final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

    // when
    await plants.replacePlant('fern', const Plant(name: 'moss'));

    // then
    expect(server.only.method, 'PUT');
    expect(server.only.target, '/plants/fern');
    expect(server.only.headers['content-type'], startsWith('application/json'));
    expect(server.only.headers['accept'], 'application/json');
    expect(server.only.json, {'name': 'moss'});
  });

  test(
    'A trigger that has completed stops the call before it is sent',
    () async {
      // given
      final server = await TestServer.answering(empty());
      final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

      // when
      final call = plants.deletePlant('fern', abortTrigger: Future.value());

      // then
      await expectLater(call, throwsA(isAborted));
      expect(server.requests, isEmpty);
    },
  );

  test('A trigger stops the call while it waits', () async {
    // given
    final hasArrived = Completer<void>();
    final server = await TestServer.answering((_) => hasArrived.complete());
    final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

    // when
    final call = plants.getPlant('fern', abortTrigger: hasArrived.future);

    // then
    await expectLater(call, throwsA(isAborted));
  });

  test('A trigger stops the call while the body arrives', () async {
    // given
    final isArriving = Completer<void>();
    final server = await TestServer.answering(
      half('application/json', Completer()),
    );
    final client = clientNoticing(isArriving.complete);
    final plants = PlantsApi(ApiClient(server.uri, client));

    // when
    final call = plants.getPlant('fern', abortTrigger: isArriving.future);

    // then
    await expectLater(call, throwsA(isAborted));
  });

  test('Any other id arrives as the one last part of the path', () async {
    // given
    final ids = [for (final text in drawnTexts(40)) 'id$text', 'a/b'];
    final server = await TestServer.answering(empty());
    final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

    // when
    for (final id in ids) {
      await plants.deletePlant(id);
    }

    // then
    expect(
      [
        for (final request in server.requests)
          Uri.parse(request.target).pathSegments,
      ],
      [
        for (final id in ids) ['plants', id],
      ],
    );
  });

  for (final id in ['', '.', '..']) {
    test('The id "$id" is refused before anything is sent', () async {
      // given
      final server = await TestServer.answering(empty());
      final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

      // when
      final call = plants.deletePlant(id);

      // then
      await expectLater(call, throwsArgumentError);
      expect(server.requests, isEmpty);
    });
  }

  test("A test's fake is accepted and can answer with a header", () async {
    // given
    final plants = FakePlants();

    // when
    final tag = await tagOf(plants);

    // then
    expect(tag, '"1"');
  });

  test("A test's fake answers 200 unless told otherwise", () async {
    // given
    final plants = FakePlants();

    // when
    final response = await plants.getPlant('fern').response;

    // then
    expect(response.statusCode, 200);
    expect(response.body, const Plant(name: 'fern'));
  });

  test('A server that is not there is an exception of the client', () async {
    // given
    final client = ApiClient(Uri.parse('http://localhost:1'), newHttpClient());

    // when
    final call = PlantsApi(client).getPlant('fern');

    // then
    await expectLater(call, throwsA(isUnreachable));
  });

  test('A success without a described body is not read', () async {
    // given
    final server = await TestServer.answering(text(202, 'not JSON'));
    final api = DefaultApi(ApiClient(server.uri, newHttpClient()));

    // when
    final response = await api.ping(body: 'hello').response;

    // then
    expect(response.statusCode, 202);
    expect(server.only.json, 'hello');
  });

  test('An operation with two tags throws one set of exceptions', () async {
    // given
    final server = await TestServer.answering(empty(409));
    final client = ApiClient(server.uri, newHttpClient());

    // when
    final calls = [
      PlantsApi(client).replacePlant,
      AdminApi(client).replacePlant,
    ];

    // then
    for (final call in calls) {
      await expectLater(
        call('fern', const Plant(name: 'moss')),
        throwsA(isA<ReplacePlantConflict>()),
      );
    }
  });
}
