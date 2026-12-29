import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:binary/binary.dart';
import 'package:clients/clients.dart';
import 'package:multipart/multipart.dart' as multipart;
import 'package:raw_parts/raw_parts.dart' as raw;
import 'package:test/test.dart';

import 'support/server.dart';

final class FakeFiles implements FilesApi {
  @override
  ApiDownload getReport({Future<void>? abortTrigger}) =>
      ApiDownload.value(Uint8List.fromList([1, 2, 3]));

  @override
  Object? noSuchMethod(Invocation invocation) => super.noSuchMethod(invocation);
}

void main() {
  group('A download', () {
    Future<FilesApi> filesAnswering(Answer answer) async {
      final server = await TestServer.answering(answer);
      return FilesApi(ApiClient(server.uri, newHttpClient()));
    }

    test('awaited is all of its bytes', () async {
      // given
      final files = await filesAnswering(
        bytes(200, [1, 2, 3], type: 'application/pdf'),
      );

      // when
      final Uint8List report = await files.getReport();

      // then
      expect(report, [1, 2, 3]);
    });

    test('streamed has its size before its body arrives', () async {
      // given
      final isRead = Completer<void>();
      final files = await filesAnswering((response) async {
        response.headers.set('content-type', 'application/pdf');
        response.contentLength = 6;
        response.bufferOutput = false;
        response.add([1, 2, 3]);
        await response.flush();
        await isRead.future;
        response.add([4, 5, 6]);
        await response.close();
      });

      // when
      final streamed = await files.getReport().streamed;
      final size = streamed.headers['content-length'];
      isRead.complete();
      final parts = await streamed.body.toList();

      // then
      expect(size, '6');
      expect(parts.expand((part) => part), [1, 2, 3, 4, 5, 6]);
    });

    test('that fails throws its class however it is read', () async {
      // given
      final files = await filesAnswering(json(404, {'detail': 'gone'}));
      final isDocumented = throwsA(
        isA<GetReportNotFound>().having(
          (failure) => failure.body.detail,
          'detail',
          'gone',
        ),
      );

      // when
      Future<Object?> awaited() => files.getReport();
      Future<Object?> streamed() => files.getReport().streamed;

      // then
      await expectLater(awaited(), isDocumented);
      await expectLater(streamed(), isDocumented);
    });

    test('awaited twice is read once', () async {
      // given
      final files = await filesAnswering(
        bytes(200, [1, 2, 3], type: 'application/pdf'),
      );
      final download = files.getReport();
      await download;

      // when
      final again = await download.response;

      // then
      expect(again.body, [1, 2, 3]);
    });

    test('answered with an undocumented status throws', () async {
      // given
      final files = await filesAnswering(json(500, {'detail': 'down'}));

      // when
      Future<Object?> streamed() => files.getReport().streamed;

      // then
      await expectLater(
        streamed(),
        throwsA(isA<UndocumentedStatusException>()),
      );
    });

    test('ends halfway when its trigger completes', () async {
      // given
      final isHalfSent = Completer<void>();
      final files = await filesAnswering(half('application/pdf', isHalfSent));

      // when
      final call = files.getReport(abortTrigger: isHalfSent.future);

      // then
      await expectLater(call, throwsA(isAborted));
    });

    test("is answered by a test's fake", () async {
      // given
      final FilesApi files = FakeFiles();

      // when
      final streamed = await files.getReport().streamed;

      // then
      expect(await streamed.body.expand((part) => part).toList(), [1, 2, 3]);
    });

    test('beside a JSON answer keeps its bytes', () async {
      // given
      final files = await filesAnswering(
        bytes(206, [0xE2, 0xFF], type: 'application/pdf'),
      );

      // when
      final answer = await files.getScan();

      // then
      expect(
        switch (answer) {
          GetScanPartialContent(:final body) => body,
          GetScanOk() => null,
        },
        [0xE2, 0xFF],
      );
    });

    test('is given for a schema whose format is binary', () async {
      // given
      final files = await filesAnswering(
        bytes(200, [7], type: 'application/octet-stream'),
      );

      // when
      final ApiDownload old = files.getOld();

      // then
      expect(await old, [7]);
    });

    test('of events is readable while they still arrive', () async {
      // given
      final isFirstRead = Completer<void>();
      final files = await filesAnswering((response) async {
        response.headers.set('content-type', 'text/event-stream');
        response.bufferOutput = false;
        response.write('data: 1\n\n');
        await response.flush();
        await isFirstRead.future;
        response.write('data: 2\n\n');
        await response.close();
      });

      // when
      final events = (await files.getEvents().streamed).body
          .transform(utf8.decoder)
          .map((event) {
            if (!isFirstRead.isCompleted) {
              isFirstRead.complete();
            }
            return event;
          });

      // then
      expect(await events.join(), 'data: 1\n\ndata: 2\n\n');
    });
  });

  group('A file as the whole body', () {
    late TestServer server;
    late FilesApi files;

    setUp(() async {
      server = await TestServer.answering(empty());
      files = FilesApi(ApiClient(server.uri, newHttpClient()));
    });

    test('is sent with its length and the media type described', () async {
      // given
      final picture = UploadFile.bytes([1, 2, 3]);

      // when
      await files.putPicture(picture);

      // then
      expect(server.only.bytes, [1, 2, 3]);
      expect(server.only.headers['content-length'], '3');
      expect(server.only.headers['content-type'], 'image/png');
    });

    test('has its own media type where a range is described', () async {
      // given
      final image = UploadFile.bytes([1], contentType: 'image/webp');

      // when
      await files.putImage(image);

      // then
      expect(server.only.headers['content-type'], 'image/webp');
    });
  });

  group('A multipart body', () {
    late TestServer server;

    Future<multipart.PhotosApi> photosAnswering(Answer answer) async {
      server = await TestServer.answering(answer);
      return multipart.PhotosApi(
        multipart.ApiClient(server.uri, newHttpClient()),
      );
    }

    String part(String name) {
      final body = latin1.decode(server.only.bytes);
      return body
          .split('--')
          .firstWhere((part) => part.contains('name="$name"'))
          .toLowerCase();
    }

    test('has a file under its name and type, and text beside it', () async {
      // given
      final photos = await photosAnswering(empty());
      final photo = multipart.UploadFile.bytes(
        [65],
        filename: 'cat.jpg',
        contentType: 'image/jpeg',
      );

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(photo: photo, caption: 'Cat'),
      );

      // then
      expect(part('photo'), contains('filename="cat.jpg"'));
      expect(part('photo'), contains('content-type: image/jpeg'));
      expect(part('photo'), endsWith('\r\n\r\na\r\n'));
      expect(part('caption'), endsWith('\r\n\r\ncat\r\n'));
      expect(part('caption'), isNot(contains('filename')));
    });

    test('is sent without the headers its encoding gives a part', () async {
      // given
      final photos = await photosAnswering(empty());

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(
          photo: multipart.UploadFile.bytes([65]),
          caption: 'Cat',
        ),
      );

      // then
      expect(part('caption'), isNot(contains('x-language')));
    });

    test("names a file without a name after its field", () async {
      // given
      final photos = await photosAnswering(empty());

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(
          photo: multipart.UploadFile.bytes([65], filename: ''),
        ),
      );

      // then
      expect(part('photo'), contains('filename="photo"'));
    });

    test('sends an object as JSON', () async {
      // given
      final photos = await photosAnswering(empty());

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(
          photo: multipart.UploadFile.bytes([65]),
          place: const multipart.Place(row: 3),
        ),
      );

      // then
      expect(part('place'), contains('content-type: application/json'));
      expect(part('place'), endsWith('{"row":3}\r\n'));
    });

    test('names the kind of JSON its encoding gives an object', () async {
      // given
      final photos = await photosAnswering(empty());

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(
          photo: multipart.UploadFile.bytes([65]),
          sheet: const multipart.Place(row: 4),
        ),
      );

      // then
      expect(part('sheet'), contains('application/vnd.place+json'));
    });

    test('has a part for each item of a list', () async {
      // given
      final photos = await photosAnswering(empty());

      // when
      await photos.addPhoto(
        multipart.AddPhotoRequest(
          photo: multipart.UploadFile.bytes([65]),
          tags: ['a', 'b'],
        ),
      );

      // then
      expect(
        'name="tags"'.allMatches(latin1.decode(server.only.bytes)),
        hasLength(2),
      );
    });

    test(
      'opens its file only when it is sent, and again when resent',
      () async {
        // given
        final photos = await photosAnswering(empty());
        var opened = 0;
        final photo = multipart.UploadFile(() {
          opened++;
          return Stream.value([65]);
        }, () async => 1);
        final body = multipart.AddPhotoRequest(photo: photo);

        // when
        final before = opened;
        await photos.addPhoto(body);
        await photos.addPhoto(body);

        // then
        expect((before, opened), (0, 2));
      },
    );

    test('stops halfway when its trigger completes', () async {
      // given
      final photos = await photosAnswering(empty());
      const half = 1024 * 1024;
      final photo = multipart.UploadFile(() async* {
        yield Uint8List(half);
        await Completer<void>().future;
      }, () async => 2 * half);

      // when
      final call = photos.addPhoto(
        multipart.AddPhotoRequest(photo: photo),
        abortTrigger: server.isReceiving,
      );

      // then
      await expectLater(call, throwsA(isAborted));
      expect(server.requests, isEmpty);
    }, timeout: const Timeout(Duration(seconds: 10)));
  });

  test('A part whose media type no class is written as is sent raw', () async {
    // given
    final server = await TestServer.answering(empty());
    final api = raw.AnonymousRawApi(raw.ApiClient(server.uri, newHttpClient()));

    // when
    await api.sendParts(
      raw.SendPartsRequest(
        leaf: '<leaf/>',
        leaves: ['one', 'two'],
        sheet: raw.UploadFile.bytes(utf8.encode('name: leaf')),
      ),
    );

    // then
    final parts = server.only.body.toLowerCase().split('--');
    String part(String text) =>
        parts.singleWhere((part) => part.contains(text));
    expect(part('<leaf/>'), contains('content-type: application/xml'));
    expect(part('one'), contains('content-type: text/plain'));
    expect(part('two'), contains('name="leaves"'));
    expect(part('name: leaf'), contains('content-type: application/yaml'));
  });

  test('A large download can be piped to a file', () async {
    // given
    const size = 64 * 1024 * 1024;
    final chunk = Uint8List(1024 * 1024);
    final server = await TestServer.answering((response) async {
      response.headers.set('content-type', 'application/pdf');
      response.contentLength = size;
      await response.addStream(
        Stream.fromIterable([
          for (var sent = 0; sent < size; sent += chunk.length) chunk,
        ]),
      );
      await response.close();
    });
    final files = FilesApi(ApiClient(server.uri, newHttpClient()));
    final folder = await Directory.systemTemp.createTemp();
    addTearDown(() => folder.delete(recursive: true));
    final file = File('${folder.path}/report.pdf');

    // when
    final streamed = await files.getReport().streamed;
    await streamed.body.pipe(file.openWrite());

    // then
    expect(await file.length(), size);
  });
}
