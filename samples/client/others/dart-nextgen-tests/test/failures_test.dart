import 'package:clients/clients.dart';
import 'package:failures/failures.dart';
import 'package:test/test.dart';

import 'support/server.dart';

Future<BedsApi> bedsAnswering(Answer answer) async {
  final server = await TestServer.answering(answer);
  return BedsApi(ApiClient(server.uri, newHttpClient()));
}

Future<Object?> failureOf(Future<Object?> call) async {
  try {
    await call;
    return null;
  } on Exception catch (exception) {
    return exception;
  }
}

void main() {
  const fault = {'detail': 'no such bed'};

  test('A failure with a body holds it', () async {
    // given
    final beds = await bedsAnswering(json(404, fault));

    // when
    final failure = await failureOf(beds.getBed('1'));

    // then
    expect(
      failure,
      isA<GetBedNotFound>()
          .having((failure) => failure.body, 'body', Fault.fromJson(fault))
          .having((failure) => failure.statusCode, 'statusCode', 404),
    );
  });

  test('Failures with one body type expose it without a switch', () async {
    // given
    final beds = await bedsAnswering(json(409, fault));

    // when
    final failure = await failureOf(beds.deleteBed('1'));

    // then
    expect(
      failure,
      isA<DeleteBedException>().having(
        (failure) => failure.body.detail,
        'detail',
        'no such bed',
      ),
    );
  });

  test("A catch of one operation's failures leaves another's alone", () async {
    // given
    final beds = await bedsAnswering(json(404, fault));

    // when
    final failure = await failureOf(beds.deleteBed('1'));

    // then
    expect(failure, isNot(isA<GetBedException>()));
  });

  test('An exact status, a range and the rest are matched in order', () async {
    // given
    final beds = await bedsAnswering(
      inTurn([json(402, fault), empty(404), json(503, fault)]),
    );

    // when
    final failures = [
      for (var call = 0; call < 3; call++) await failureOf(beds.rentBed('1')),
    ];

    // then
    expect(failures, [
      isA<RentBedPaymentRequired>(),
      isA<RentBedClientFailure>(),
      isA<RentBedOther>(),
    ]);
  });

  test("A proxy's answer is an undocumented status holding its text", () async {
    // given
    final beds = await bedsAnswering(
      text(502, '<h1>Bad</h1>', type: 'text/html'),
    );

    // when
    final failure = await failureOf(beds.getBed('1'));

    // then
    expect(
      failure,
      isA<UndocumentedStatusException>()
          .having((failure) => failure.statusCode, 'statusCode', 502)
          .having((failure) => failure.body.text, 'text', '<h1>Bad</h1>'),
    );
  });

  test('A failure described without a body holds what was sent', () async {
    // given
    final beds = await bedsAnswering(
      inTurn([empty(410), text(410, 'moved away')]),
    );

    // when
    final failures = [
      for (var call = 0; call < 2; call++) await failureOf(beds.getBed('1')),
    ];

    // then
    expect(
      failures,
      [
        for (final sent in ['', 'moved away'])
          isA<GetBedGone>().having((failure) => failure.body.text, 'text', sent),
      ],
    );
  });

  test('A body that is not text is still held, and does not throw', () async {
    // given
    const sent = [0xff, 0xd8, 0x00];
    final files = await bedsAnswering(bytes(200, sent, type: 'image/jpeg'));

    // when
    final failure = await failureOf(files.getBed('1'));

    // then
    expect(
      failure,
      isA<UndecodableBodyException>().having(
        (failure) => failure.body.text,
        'text',
        isNotEmpty,
      ),
    );
  });

  test('A failure after a redirect knows the address it came from', () async {
    // given
    final beds = await bedsAnswering(
      inTurn([
        (response) => response.redirect(Uri.parse('/beds/2'), status: 303),
        json(500, fault),
      ]),
    );

    // when
    final failure = await failureOf(beds.getLatest());

    // then
    expect(
      failure,
      isA<ApiException>().having(
        (failure) => addressOf(failure.rawResponse)?.path,
        'address',
        '/beds/2',
      ),
    );
  });

  test('A failure names its class and status', () async {
    // given
    final beds = await bedsAnswering(json(404, fault));

    // when
    final failure = await failureOf(beds.getBed('1'));

    // then
    expect('$failure', 'GetBedNotFound: status 404');
  });

  test('A documented status with the wrong body holds the cause', () async {
    // given
    final beds = await bedsAnswering(
      text(409, '<h1>No</h1>', type: 'text/html'),
    );

    // when
    final failure = await failureOf(beds.deleteBed('1'));

    // then
    expect(
      failure,
      isA<UndecodableBodyException>()
          .having((failure) => failure.statusCode, 'statusCode', 409)
          .having((failure) => failure.body.text, 'text', '<h1>No</h1>')
          .having((failure) => failure.cause, 'cause', isFormatException),
    );
  });

  test('A success with half a JSON object cannot be decoded', () async {
    // given
    final beds = await bedsAnswering(
      text(200, '{"name": ', type: 'application/json'),
    );

    // when
    final failure = await failureOf(beds.getBed('1'));

    // then
    expect(failure, isA<UndecodableBodyException>());
  });

  test('One handler takes every failure that has a body', () async {
    // given
    final beds = await bedsAnswering(inTurn([json(404, fault), empty(410)]));
    Future<String> handled() async {
      try {
        await beds.getBed('1');
        return 'nothing';
      } on ApiExceptionWithBody<Fault> catch (failure) {
        return failure.body.detail;
      } on ApiException catch (failure) {
        return '${failure.statusCode}';
      }
    }

    // when
    final results = [await handled(), await handled()];

    // then
    expect(results, ['no such bed', '410']);
  });

  test('A redirect the client follows gives the answer at its end', () async {
    // given
    final beds = await bedsAnswering(
      inTurn([
        (response) => response.redirect(Uri.parse('/beds/2'), status: 303),
        json(200, {'name': 'north'}),
      ]),
    );

    // when
    final response = await beds.getLatest().response;

    // then
    expect(response.body.name, 'north');
    expect(addressOf(response.rawResponse)?.path, '/beds/2');
  });

  test('A redirect the client hands over is a class of its own', () async {
    // given
    final server = await TestServer.answering(
      (response) => response.redirect(Uri.parse('/beds/2'), status: 303),
    );
    final client = ApiClient(server.uri, clientNotFollowingRedirects());

    // when
    final failure = await failureOf(BedsApi(client).getLatest());

    // then
    expect(failure, isA<GetLatestSeeOther>());
  });
}
