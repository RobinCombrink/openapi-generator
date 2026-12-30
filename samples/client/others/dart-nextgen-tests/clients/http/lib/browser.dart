import 'package:http/browser_client.dart';
import 'package:http/http.dart' as http;
import 'package:test/test.dart';

http.Client clientSendingCredentials() {
  // ignore: deprecated_member_use
  final client = BrowserClient()..withCredentials = true;
  addTearDown(client.close);
  return client;
}
