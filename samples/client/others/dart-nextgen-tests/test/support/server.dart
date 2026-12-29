import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:test/test.dart';

final class ReceivedRequest {
  const ReceivedRequest(this.method, this.target, this.headers, this.bytes);

  final String method;
  final String target;
  final Map<String, String> headers;
  final List<int> bytes;

  String get body => utf8.decode(bytes);

  Object? get json => jsonDecode(body);

  String get query => Uri.decodeComponent(target.split('?').last);
}

typedef Answer = FutureOr<void> Function(HttpResponse response);

final class TestServer {
  TestServer._(this._server, this._answerTo);

  final HttpServer _server;
  final Answer Function(ReceivedRequest request) _answerTo;
  final List<ReceivedRequest> requests = [];
  final Completer<void> _isReceiving = Completer();

  Future<void> get isReceiving => _isReceiving.future;

  Uri get uri => Uri.parse('http://localhost:${_server.port}');

  ReceivedRequest get only => requests.single;

  static Future<TestServer> answering(Answer answer) =>
      answeringEach((_) => answer);

  static Future<TestServer> answeringEach(
    Answer Function(ReceivedRequest request) answerTo,
  ) async {
    final server = TestServer._(
      await HttpServer.bind(InternetAddress.loopbackIPv4, 0),
      answerTo,
    );
    server._server.listen(server._receive);
    addTearDown(() => server._server.close(force: true));
    return server;
  }

  Future<void> _receive(HttpRequest request) async {
    final bytes = <int>[];
    try {
      await request.forEach((some) {
        if (!_isReceiving.isCompleted) _isReceiving.complete();
        bytes.addAll(some);
      });
    } on HttpException {
      return;
    }
    final headers = <String, String>{};
    request.headers.forEach(
      (name, values) => headers[name] = values.join(', '),
    );
    final received = ReceivedRequest(
      request.method,
      '${request.uri}',
      headers,
      bytes,
    );
    requests.add(received);
    await _answerTo(received)(request.response);
  }
}

Answer json(
  int status,
  Object? body, {
  Map<String, String> headers = const {},
}) =>
    text(status, jsonEncode(body), type: 'application/json', headers: headers);

Answer text(
  int status,
  String body, {
  String type = 'text/plain; charset=utf-8',
  Map<String, String> headers = const {},
}) => bytes(status, utf8.encode(body), type: type, headers: headers);

Answer bytes(
  int status,
  List<int> body, {
  required String type,
  Map<String, String> headers = const {},
}) => (response) async {
  response.statusCode = status;
  headers.forEach(response.headers.set);
  response.headers.set('content-type', type);
  response.contentLength = body.length;
  response.add(body);
  await response.close();
};

Answer empty([int status = 204]) => (response) async {
  response.statusCode = status;
  await response.close();
};

Answer half(String type, Completer<void> whenHalfSent) => (response) async {
  response.headers.set('content-type', type);
  response.contentLength = 1000;
  response.bufferOutput = false;
  response.write('{"name": "');
  await response.flush();
  whenHalfSent.complete();
};

Answer inTurn(List<Answer> answers) {
  var next = 0;
  return (response) => answers[next++](response);
}
