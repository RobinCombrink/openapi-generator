import 'package:clients/clients.dart';
import 'package:parameters/parameters.dart';
import 'package:test/test.dart';

import 'support/drawn.dart';
import 'support/server.dart';

void main() {
  const colour = Colour(r: 100, g: 200, b: 150);
  const list = ['blue', 'black', 'brown'];
  late TestServer server;
  late ApiClient client;

  setUp(() async {
    server = await TestServer.answering(empty());
    client = ApiClient(server.uri, newHttpClient());
  });

  group('A path', () {
    test('in the simple style joins an object with commas', () async {
      // given
      final styles = StylesApi(client);

      // when
      await styles.sendSimple(colour, colour);

      // then
      expect(
        Uri.decodeFull(server.only.target),
        '/simple/R,100,G,200,B,150/R=100,G=200,B=150',
      );
    });

    test('in the label style starts each value with a dot', () async {
      // given
      final styles = StylesApi(client);

      // when
      await styles.sendLabel('blue', list, list, colour, colour);

      // then
      expect(
        Uri.decodeFull(server.only.target),
        '/label/.blue.blue,black,brown.blue.black.brown'
        '.R,100,G,200,B,150.R=100.G=200.B=150',
      );
    });

    test('in the matrix style starts each value with its name', () async {
      // given
      final styles = StylesApi(client);

      // when
      await styles.sendMatrix('blue', list, list, colour, colour);

      // then
      expect(
        Uri.decodeFull(server.only.target),
        '/matrix/;one=blue;list=blue,black,brown'
        ';listExploded=blue;listExploded=black;listExploded=brown'
        ';object=R,100,G,200,B,150;R=100;G=200;B=150',
      );
    });

    test('in the matrix style names an empty text alone', () async {
      // given
      final styles = StylesApi(client);

      // when
      await styles.sendMatrix('', list, list, colour, colour);

      // then
      expect(server.only.target, startsWith('/matrix/;one;list='));
    });
  });

  group('A query', () {
    Future<String> sent(ApiCall<void> Function(QueryApi query) send) async {
      await send(QueryApi(client));
      return server.only.query;
    }

    final cases = <(String, ApiCall<void> Function(QueryApi), String)>[
      (
        'repeats the name of a list',
        (query) => query.sendQuery(tags: ['a', 'b']),
        'tags=a&tags=b',
      ),
      (
        'joins a list with commas where it is not exploded',
        (query) => query.sendQuery(joined: ['a', 'b']),
        'joined=a,b',
      ),
      (
        'joins a list with spaces',
        (query) => query.sendQuery(spaced: list),
        'spaced=blue black brown',
      ),
      (
        'joins a list with pipes',
        (query) => query.sendQuery(piped: list),
        'piped=blue|black|brown',
      ),
      (
        'joins an object with spaces',
        (query) => query.sendQuery(spacedColour: colour),
        'spacedColour=R 100 G 200 B 150',
      ),
      (
        'joins an object with pipes',
        (query) => query.sendQuery(pipedColour: colour),
        'pipedColour=R|100|G|200|B|150',
      ),
      (
        'sends an empty text that is not exploded',
        (query) => query.sendQuery(joinedText: ''),
        'joinedText=',
      ),
      (
        'names each field of an object',
        (query) => query.sendQuery(colour: colour),
        'R=100&G=200&B=150',
      ),
      (
        'joins an object that is not exploded',
        (query) => query.sendQuery(joinedColour: colour),
        'joinedColour=R,100,G,200,B,150',
      ),
      (
        'writes a deep object with brackets',
        (query) => query.sendQuery(deep: colour),
        'deep[R]=100&deep[G]=200&deep[B]=150',
      ),
      (
        'numbers a list in a deep object',
        (query) =>
            query.sendQuery(lines: const [Line(amount: 1), Line(amount: 3)]),
        'lines[0][amount]=1&lines[1][amount]=3',
      ),
      (
        'writes a large whole number with all of its digits',
        (query) => query.sendQuery(ratio: 9223372036854775808.0),
        'ratio=9223372036854775808',
      ),
      ('sends an empty text', (query) => query.sendQuery(text: ''), 'text='),
      (
        'sends an object described as JSON as its JSON',
        (query) => query.sendQuery(filter: const Line(amount: 1)),
        'filter={"amount":1}',
      ),
      (
        'keeps the day of a date',
        (query) => query.sendQuery(day: DateTime(2026, 12, 26)),
        'day=2026-12-26',
      ),
      (
        'sends a time in UTC',
        (query) =>
            query.sendQuery(moment: DateTime.utc(2026, 12, 26, 12).toLocal()),
        'moment=2026-12-26T12:00:00.000Z',
      ),
    ];
    for (final (behaviour, send, expected) in cases) {
      test(behaviour, () async {
        // given
        final call = send;

        // when
        final query = await sent(call);

        // then
        expect(query, expected);
      });
    }

    test('leaves the characters allowReserved allows unescaped', () async {
      // given
      final query = QueryApi(client);

      // when
      await query.sendQuery(path: r"a/b:c?d=e,f;g!h(i)*j'k$l@m+n&o=p");

      // then
      expect(
        server.only.target,
        r"/query?path=a/b:c?d=e,f;g!h(i)*j'k$l@m+n&o=p",
      );
    });

    test('keeps the escapes an app wrote where it allows reserved', () async {
      // given
      final query = QueryApi(client);

      // when
      await query.sendQuery(path: 'a%2Fb %26 5% é');

      // then
      expect(server.only.target, '/query?path=a%2Fb%20%26%205%25%20%C3%A9');
    });

    test('arrives as the one value the app gave, whatever it holds', () async {
      // given
      final texts = [...drawnTexts(40), 'a&b=c/d'];
      final query = QueryApi(client);

      // when
      for (final text in texts) {
        await query.sendQuery(text: text);
      }

      // then
      expect(
        [
          for (final request in server.requests)
            Uri.parse(request.target).queryParametersAll,
        ],
        [
          for (final text in texts)
            {
              'text': [text],
            },
        ],
      );
    });

    test('leaves out an empty list and a default', () async {
      // given
      final query = QueryApi(client);

      // when
      await query.sendQuery(tags: []);

      // then
      expect(server.only.target, '/query');
    });
  });

  group('A header', () {
    test('that allows null is left out where it is null', () async {
      // given
      final headers = HeadersApi(client);

      // when
      await headers.sendHeaders(owner: 'ada');
      await headers.sendHeaders(owner: 'ada', ifMatch: null);

      // then
      expect(
        [for (final request in server.requests) request.headers['if-match']],
        [null, null],
      );
    });

    test('joins a list with commas', () async {
      // given
      final headers = HeadersApi(client);

      // when
      await headers.sendHeaders(owner: 'ada', xTags: list);

      // then
      expect(server.only.headers['x-tags'], 'blue,black,brown');
    });

    test('names each field of an exploded object', () async {
      // given
      final headers = HeadersApi(client);

      // when
      await headers.sendHeaders(owner: 'ada', xColour: colour);

      // then
      expect(server.only.headers['x-colour'], 'R=100,G=200,B=150');
    });

    test('with an object inside an object is text sent as given', () async {
      // given
      final headers = HeadersApi(client);

      // when
      await headers.sendHeaders(owner: 'ada', xFilter: 'age.min=3');

      // then
      expect(server.only.headers['x-filter'], 'age.min=3');
    });
  });

  test('A cookie parameter is sent in the Cookie header', () async {
    // given
    final headers = HeadersApi(client);

    // when
    await headers.sendHeaders(owner: 'ada', theme: 'dark');

    // then
    expect(server.only.headers['cookie'], 'theme=dark');
  });
}
