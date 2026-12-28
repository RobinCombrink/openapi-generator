import 'package:http/http.dart' as http;
import 'package:http/retry.dart';
import 'package:multipart/multipart.dart';

http.Client retrying(http.Client client) =>
    RetryClient(client, when: (response) => response.statusCode == 503);

final class WithoutRedirects extends http.BaseClient {
  WithoutRedirects(this._client);

  final http.Client _client;

  @override
  Future<http.StreamedResponse> send(http.BaseRequest request) =>
      _client.send(request..followRedirects = false);

  @override
  void close() => _client.close();
}

final class Session {
  Session(this.token, this._refresh);

  String token;
  final Future<String> Function() _refresh;
  Future<void>? _refreshing;

  Future<void> refresh() => _refreshing ??= _renew();

  Future<void> _renew() async {
    try {
      token = await _refresh();
    } finally {
      _refreshing = null;
    }
  }
}

http.Client refreshing(http.Client client, Session session) => RetryClient(
  client,
  retries: 1,
  when: (response) => response.statusCode == 401,
  delay: (_) => Duration.zero,
  onRetry: (request, response, _) async {
    await session.refresh();
    request.headers['authorization'] = 'Bearer ${session.token}';
  },
);

UploadFile counted(UploadFile file, void Function(int sent) onSent) {
  Stream<List<int>> open() {
    var sent = 0;
    return file.open().map((bytes) {
      onSent(sent += bytes.length);
      return bytes;
    });
  }

  return UploadFile(
    open,
    file.length,
    filename: file.filename,
    contentType: file.contentType,
  );
}

Future<Uri?> addressAnswering(ApiCall<Object?> call) async =>
    switch ((await call.response).rawResponse) {
      http.BaseResponseWithUrl(:final url) => url,
      _ => null,
    };
