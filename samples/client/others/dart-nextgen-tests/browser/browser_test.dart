import 'package:async/async.dart';
import 'package:clients/clients.dart';
import 'package:models/models.dart' as models;
import 'package:multipart/multipart.dart' as multipart;
import 'package:operations/operations.dart' as operations;
import 'package:response_headers/response_headers.dart' as headers;
import 'package:several_bodies/several_bodies.dart' as bodies;
import 'package:test/test.dart';

const _isJavaScript = identical(0, 0.0);
const _isBrowser = bool.fromEnvironment('dart.library.js_interop');

void main() {
  late StreamQueue<Object?> server;
  late Uri base;

  setUp(() async {
    server = StreamQueue(spawnHybridUri('server.dart').stream);
    base = Uri.parse('${await server.next}');
  });

  test('A request stopped before its answer ends as aborted', () async {
    // given
    final plants = operations.PlantsApi(
      operations.ApiClient(base, newHttpClient()),
    );

    // when
    final call = plants.getPlant('silent', abortTrigger: server.next);

    // then
    await expectLater(call, throwsA(isAborted));
  });

  test('A request stopped during its answer ends as aborted', () async {
    // given
    final plants = operations.PlantsApi(
      operations.ApiClient(base, newHttpClient()),
    );

    // when
    final call = plants.getPlant('half', abortTrigger: server.next);

    // then
    await expectLater(call, throwsA(isAborted));
  });

  test('A number JavaScript cannot hold is rounded there only', () async {
    // given
    final api = bodies.BodiesApi(bodies.ApiClient(base, newHttpClient()));

    // when
    final answer = await api.createReport();

    // then
    expect(
      switch (answer) {
        bodies.CreateReportAccepted(:final body) => '${body.place}',
        bodies.CreateReportOk() => 'done',
      },
      _isJavaScript ? '9007199254740992' : '9007199254740993',
    );
  });

  test('A header the server does not expose to a page is null', () async {
    // given
    final users = headers.UsersApi(headers.ApiClient(base, newHttpClient()));

    // when
    final answered = (await users.getUser('exposed').response).headers;

    // then
    expect(answered.eTag, '"1"');
    expect(answered.xRateLimitRemaining, _isBrowser ? isNull : 7);
  });

  test('A file is sent', () async {
    // given
    final photos = multipart.PhotosApi(
      multipart.ApiClient(base, newHttpClient()),
    );
    final photo = multipart.UploadFile.bytes('leaf'.codeUnits);

    // when
    await photos.addPhoto(multipart.AddPhotoRequest(photo: photo));

    // then
    expect(
      await server.next,
      allOf(startsWith('POST '), contains('name="photo"'), contains('leaf')),
    );
  });

  test('A whole number is read as a number with a fraction', () {
    // given
    const json = {'id': 'fern', 'growth': 'grown', 'height': 1};

    // when
    final double? height = models.Plant.fromJson(json).height;

    // then
    expect(height, 1.0);
  });
}
