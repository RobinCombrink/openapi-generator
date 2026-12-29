import 'package:clients/clients.dart';
import 'package:http/http.dart' as http;
import 'package:http/retry.dart';
import 'package:multipart/multipart.dart';
import 'package:test/test.dart';

import '../../../test/support/server.dart';

void main() {
  test('A file is sent whole each time a RetryClient tries', () async {
    // given
    final server = await TestServer.answering(inTurn([empty(503), empty()]));
    final http.Client client = RetryClient(
      newHttpClient(),
      delay: (_) => Duration.zero,
    );
    final photos = PhotosApi(ApiClient(server.uri, client));
    final photo = UploadFile.bytes(List.filled(100000, 65));

    // when
    await photos.addPhoto(AddPhotoRequest(photo: photo));

    // then
    expect(
      [for (final request in server.requests) request.bytes.length > 100000],
      [true, true],
    );
  });
}
