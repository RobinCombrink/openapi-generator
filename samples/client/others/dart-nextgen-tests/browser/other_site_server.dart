import 'dart:io';

import 'package:stream_channel/stream_channel.dart';

Future<void> hybridMain(StreamChannel<Object?> channel) async {
  final server = await HttpServer.bind(InternetAddress.loopbackIPv4, 0);
  server.listen((request) async {
    final response = request.response;
    response.headers
      ..set(
        'access-control-allow-origin',
        request.headers.value('origin') ?? '*',
      )
      ..set('access-control-allow-credentials', 'true')
      ..set('access-control-allow-headers', '*')
      ..set('vary', 'origin');
    if (request.method == 'OPTIONS') {
      return response.close();
    }
    switch (request.uri.path) {
      case '/sign-in/session':
        response.headers.set(
          'set-cookie',
          'session=s1; SameSite=None; Secure; Path=/',
        );
        channel.sink.add('signed in');
      case '/session':
        channel.sink.add(request.headers.value('cookie'));
    }
    response.statusCode = 204;
    await response.close();
  });
  channel.sink.add('http://127.0.0.1:${server.port}');
}
