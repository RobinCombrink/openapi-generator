import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:stream_channel/stream_channel.dart';

const _json = 'application/json';

Future<void> hybridMain(StreamChannel<Object?> channel) async {
  final server = await HttpServer.bind(InternetAddress.loopbackIPv4, 0);
  server.listen((request) => _answer(request, channel.sink));
  channel.sink.add('http://localhost:${server.port}');
}

Future<void> _answer(HttpRequest request, StreamSink<Object?> page) async {
  final response = request.response;
  response.headers
    ..set('access-control-allow-origin', '*')
    ..set('access-control-allow-methods', 'GET, POST, PUT, PATCH, DELETE')
    ..set('access-control-allow-headers', '*')
    ..set('access-control-expose-headers', 'etag');
  if (request.method == 'OPTIONS') {
    return response.close();
  }
  final body = await utf8.decodeStream(request);
  switch (request.uri.path) {
    case '/users/exposed':
      response.headers
        ..set('content-type', _json)
        ..set('etag', '"1"')
        ..set('x-ratelimit-remaining', '7');
      response.write('{"uuid":"u"}');
    case '/plants/silent':
      page.add('received');
      return;
    case '/plants/half':
      response.headers.set('content-type', _json);
      response.contentLength = 1000;
      response.bufferOutput = false;
      response.write('{"name": "');
      await response.flush();
      page.add('received');
      return;
    case '/report':
      response.statusCode = 202;
      response.headers.set('content-type', _json);
      response.write('{"place":9007199254740993}');
    default:
      page.add('${request.method} $body');
      response.statusCode = 204;
  }
  await response.close();
}
