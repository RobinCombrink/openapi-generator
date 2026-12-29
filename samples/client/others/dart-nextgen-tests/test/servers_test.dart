import 'package:clients/clients.dart';
import 'package:servers/servers.dart';
import 'package:test/test.dart';

import 'support/server.dart';

void main() {
  test("A document's address is an enum value", () {
    // given
    const server = Server.production;

    // when
    final uri = server.uri;

    // then
    expect(uri, Uri.parse('https://api.example.com/v1/'));
  });

  test('An address with variables has its defaults filled in', () {
    // given
    const server = Server.regional;

    // when
    final uri = server.uri;

    // then
    expect(uri, Uri.parse('https://eu.example.com/live'));
  });

  test('An address is built from the variables given', () {
    // given
    const region = ServerRegion.us;

    // when
    final uris = [Server.regionalUri(), Server.regionalUri(region: region)];

    // then
    expect(uris, [
      Uri.parse('https://eu.example.com/live'),
      Uri.parse('https://us.example.com/live'),
    ]);
  });

  test(
    "An operation with its own server uses it from the document's",
    () async {
      // given
      final bases = [
        Server.production.uri,
        Uri.parse('https://api.example.com/v1'),
        Server.regionalUri(region: ServerRegion.us),
        Server.backup.uri,
      ];

      final sent = <Uri>[];

      // when
      for (final base in bases) {
        await PlantsApi(ApiClient(base, clientRecording(sent))).uploadFile();
      }

      // then
      expect(sent, hasLength(4));
      expect(sent.toSet(), {Uri.parse('https://files.example.com/files')});
    },
  );

  test('An operation with its own server follows any other address', () async {
    // given
    final server = await TestServer.answering(empty());
    final plants = PlantsApi(ApiClient(server.uri, newHttpClient()));

    // when
    await plants.uploadFile();

    // then
    expect(server.only.target, '/files');
  });

  test('A path is kept in front of an operation', () async {
    // given
    final server = await TestServer.answering(empty());
    final bases = [server.uri.resolve('/v1'), server.uri.resolve('/v1/')];

    // when
    for (final base in bases) {
      await PlantsApi(ApiClient(base, newHttpClient())).listPlants();
    }

    // then
    expect(
      [for (final request in server.requests) request.target],
      ['/v1/plants', '/v1/plants'],
    );
  });
}
