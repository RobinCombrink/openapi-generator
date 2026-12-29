import 'dart:convert';
import 'dart:typed_data';

import 'package:clients/clients.dart';
import 'package:form/form.dart' as form;
import 'package:several_bodies/several_bodies.dart' as several;
import 'package:test/test.dart';
import 'package:text/text.dart' as text_bodies;

import 'support/server.dart';

void main() {
  group('A form', () {
    late TestServer server;
    late form.CustomersApi customers;

    setUp(() async {
      server = await TestServer.answering(empty());
      customers = form.CustomersApi(
        form.ApiClient(server.uri, newHttpClient()),
      );
    });

    test('repeats a list and sends an object as JSON', () async {
      // given
      const customer = form.Customer(
        name: 'Ada B',
        tags: ['a', 'b'],
        address: form.Address(city: 'Oslo'),
      );

      // when
      await customers.addCustomer(customer);

      // then
      expect(
        server.only.headers['content-type'],
        startsWith('application/x-www-form-urlencoded'),
      );
      expect(
        Uri.decodeQueryComponent(server.only.body),
        'name=Ada B&tags=a&tags=b&address={"city":"Oslo"}',
      );
      expect(server.only.body, startsWith('name=Ada+B&'));
    });

    test('follows the style its encoding gives a field', () async {
      // given
      const customer = form.Customer(
        name: 'Ada',
        tags: ['a', 'b'],
        address: form.Address(city: 'Oslo', lines: ['x', 'y']),
      );

      // when
      await customers.addNestedCustomer(customer);

      // then
      expect(
        Uri.decodeQueryComponent(server.only.body),
        'name=Ada&tags=a,b'
        '&address[city]=Oslo&address[lines][0]=x&address[lines][1]=y',
      );
    });

    test('arrives as the app gave it where it allows reserved', () async {
      // given
      const site = 'a/b?c=[d]&e%2Ff g+h#i';
      const customer = form.Customer(name: 'Ada', site: site);

      // when
      await customers.addNestedCustomer(customer);

      // then
      expect(Uri.splitQueryString(server.only.body), {
        'name': 'Ada',
        'site': site,
      });
    });

    test('sends an empty text', () async {
      // given
      const customer = form.Customer(name: 'Ada', email: '');

      // when
      await customers.addCustomer(customer);

      // then
      expect(server.only.body, 'name=Ada&email=');
    });

    test('leaves out a field that is null', () async {
      // given
      const customer = form.Customer(name: 'Ada');

      // when
      await customers.addCustomer(customer);

      // then
      expect(server.only.body, 'name=Ada');
    });
  });

  group('Several successes', () {
    Future<several.BodiesApi> bodiesAnswering(Answer answer) async {
      final server = await TestServer.answering(answer);
      return several.BodiesApi(several.ApiClient(server.uri, newHttpClient()));
    }

    test(
      'with one body type give the body, and the status beside it',
      () async {
        // given
        final bodies = await bodiesAnswering(json(201, {'name': 'fern'}));

        // when
        final response = await bodies.savePlant().response;

        // then
        expect(response.body, const several.Plant(name: 'fern'));
        expect(response.statusCode, 201);
      },
    );

    test('of a body or nothing give null for nothing', () async {
      // given
      final bodies = await bodiesAnswering(empty());

      // when
      final several.Plant? left = await bodies.uprootPlant();

      // then
      expect(left, isNull);
    });

    test('with different bodies give a class for each status', () async {
      // given
      final bodies = await bodiesAnswering(json(202, {'place': 3}));

      // when
      final answer = await bodies.createReport();

      // then
      expect(switch (answer) {
        several.CreateReportOk(:final body) => body.pages,
        several.CreateReportAccepted(:final body) => body.place,
      }, 3);
    });

    test('refuse a status the document does not list', () async {
      // given
      final bodies = await bodiesAnswering(json(207, {'place': 3}));

      // when
      final call = bodies.createReport();

      // then
      await expectLater(
        call,
        throwsA(isA<several.UndocumentedStatusException>()),
      );
    });
  });

  test('An answer in two forms has a method asking for each', () async {
    // given
    final server = await TestServer.answering(
      inTurn([
        json(200, {'sha': 'f00'}),
        text(200, '+1', type: 'text/x-diff'),
      ]),
    );
    final bodies = several.BodiesApi(
      several.ApiClient(server.uri, newHttpClient()),
    );

    // when
    final several.Commit commit = await bodies.getCommit();
    final String diff = await bodies.getCommitAsDiff();

    // then
    expect((commit.sha, diff), ('f00', '+1'));
    expect(
      [for (final request in server.requests) request.headers['accept']],
      ['application/json', 'text/x-diff, application/json'],
    );
  });

  test(
    'A body with a file offered in two forms is sent as multipart',
    () async {
      // given
      final server = await TestServer.answering(empty());
      final bodies = several.BodiesApi(
        several.ApiClient(server.uri, newHttpClient()),
      );

      // when
      await bodies.upload(
        several.Upload(file: several.UploadFile.bytes([1, 2, 3])),
      );

      // then
      expect(
        server.only.headers['content-type'],
        startsWith('multipart/form-data'),
      );
    },
  );

  group('Text', () {
    late TestServer server;

    Future<text_bodies.TextApi> answering(Answer answer) async {
      server = await TestServer.answering(answer);
      return text_bodies.TextApi(
        text_bodies.ApiClient(server.uri, newHttpClient()),
      );
    }

    test('is read in the encoding the answer names, or in UTF-8', () async {
      // given
      final api = await answering(
        inTurn([
          bytes(
            200,
            latin1.encode('é'),
            type: 'text/plain; charset=iso-8859-1',
          ),
          bytes(200, utf8.encode('é'), type: 'text/plain'),
        ]),
      );

      // when
      final names = [await api.getName(), await api.getName()];

      // then
      expect(names, ['é', 'é']);
    });

    test('in JSON is read where it is empty', () async {
      // given
      final api = await answering(json(200, ''));

      // when
      final motto = await api.getMotto();

      // then
      expect(motto, '');
    });

    test('in JSON is handed over as it arrived by a failure', () async {
      // given
      final api = await answering(json(500, 'down'));

      // when
      final call = api.getMotto();

      // then
      await expectLater(
        call,
        throwsA(
          isA<text_bodies.UndocumentedStatusException>().having(
            (failure) => failure.body.text,
            'text',
            '"down"',
          ),
        ),
      );
    });

    test('is sent in UTF-8', () async {
      // given
      final api = await answering(empty());

      // when
      await api.putName('é');

      // then
      expect(server.only.bytes, Uint8List.fromList(utf8.encode('é')));
      expect(server.only.headers['content-type'], 'text/plain; charset=utf-8');
    });

    test('that is JSON under another name is sent and read as JSON', () async {
      // given
      final api = await answering(
        text(200, '{"name":"Ada"}', type: 'application/scim+json'),
      );

      // when
      final user = await api.addUser(const text_bodies.User(name: 'Ada'));

      // then
      expect(user, const text_bodies.User(name: 'Ada'));
      expect(
        server.only.headers['content-type'],
        startsWith('application/scim+json'),
      );
    });

    test('of any media type with an object is JSON', () async {
      // given
      final api = await answering(json(200, {'name': 'Ada'}));

      // when
      await api.addAny(const text_bodies.User(name: 'Ada'));

      // then
      expect(
        server.only.headers['content-type'],
        startsWith('application/json'),
      );
      expect(server.only.json, {'name': 'Ada'});
    });

    test('in XML is handed over as it stands', () async {
      // given
      final api = await answering(
        text(200, '<user/>', type: 'application/xml'),
      );

      // when
      final String feed = await api.getFeed();

      // then
      expect(feed, '<user/>');
    });
  });
}
