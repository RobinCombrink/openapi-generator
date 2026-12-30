import 'package:dio/browser.dart';
import 'package:dio/dio.dart';
import 'package:test/test.dart';

Dio clientSendingCredentials() {
  final client = Dio()
    ..httpClientAdapter = BrowserHttpClientAdapter(withCredentials: true);
  addTearDown(client.close);
  return client;
}
