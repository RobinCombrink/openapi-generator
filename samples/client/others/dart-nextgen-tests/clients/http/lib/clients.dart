import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:test/test.dart';

final class _Changing extends http.BaseClient {
  _Changing(this._change);

  final void Function(http.BaseRequest request) _change;
  final http.Client _client = http.Client();

  @override
  Future<http.StreamedResponse> send(http.BaseRequest request) {
    _change(request);
    return _client.send(request);
  }

  @override
  void close() => _client.close();
}

http.Client newHttpClient() {
  final client = http.Client();
  addTearDown(client.close);
  return client;
}

http.Client clientAdding(String name, String value) {
  final client = _Changing((request) => request.headers[name] = value);
  addTearDown(client.close);
  return client;
}

http.Client clientNotFollowingRedirects() {
  final client = _Changing((request) => request.followRedirects = false);
  addTearDown(client.close);
  return client;
}

http.Client clientRecording(List<Uri> sent) => MockClient((request) async {
  sent.add(request.url);
  return http.Response('', 204);
});

final Matcher isAborted = isA<http.RequestAbortedException>();

final Matcher isUnreachable = isA<http.ClientException>();

Uri? addressOf(http.BaseResponse response) => switch (response) {
  http.BaseResponseWithUrl(:final url) => url,
  _ => null,
};
