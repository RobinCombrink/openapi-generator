import 'package:limits/limits.dart';
import 'package:test/test.dart';

void main() {
  test('A limit is a constant the app can read', () {
    // given
    const limits = SeedLimits.name;

    // when
    final maximum = limits.maxLength;

    // then
    expect(maximum, 5);
  });

  test('A text is a problem below its shortest and above its longest', () {
    // given
    final names = [for (var length = 0; length <= 12; length++) 'n' * length];

    // when
    final problems = names.map(SeedLimits.name.check);

    // then
    expect(problems, [
      isA<TooShort>().having((problem) => problem.minLength, 'minLength', 1),
      for (var length = 1; length <= 5; length++) isNull,
      for (var length = 6; length <= 12; length++)
        isA<TooLong>().having((problem) => problem.maxLength, 'maxLength', 5),
    ]);
  });

  test('A text is counted in characters as the specification counts them', () {
    // given
    const thumbs = '👍👍👍👍';

    // when
    final problem = SeedLimits.name.check(thumbs);

    // then
    expect(problem, isNull);
  });

  test('A text unlike its pattern is a problem', () {
    // given
    const code = 'A1';

    // when
    final problem = SeedLimits.code.check(code);

    // then
    expect(problem, isA<WrongPattern>());
  });

  test('A number is allowed above its exclusive minimum up to its maximum', () {
    // given
    final weights = [
      for (var tenths = -5; tenths <= 105; tenths++) tenths / 10,
    ];

    // when
    final problems = weights.map(SeedLimits.weight.check);

    // then
    expect(problems, [
      for (var tenths = -5; tenths <= 0; tenths++)
        isA<NotGreaterThan>().having(
          (problem) => problem.exclusiveMinimum,
          'exclusiveMinimum',
          0,
        ),
      for (var tenths = 1; tenths <= 100; tenths++) isNull,
      for (var tenths = 101; tenths <= 105; tenths++)
        isA<TooLarge>().having((problem) => problem.maximum, 'maximum', 10),
    ]);
  });

  test('A number is allowed from its minimum to below its exclusive maximum', () {
    // given
    const limits = NumberLimits(minimum: 1, exclusiveMaximum: 3);

    // when
    final problems = [0, 1, 2, 3, 4].map(limits.check);

    // then
    final isNotLessThanThree = isA<NotLessThan>().having(
      (problem) => problem.exclusiveMaximum,
      'exclusiveMaximum',
      3,
    );
    expect(problems, [
      isA<TooSmall>().having((problem) => problem.minimum, 'minimum', 1),
      isNull,
      isNull,
      isNotLessThanThree,
      isNotLessThanThree,
    ]);
  });

  test('A number between two multiples is a problem', () {
    // given
    final weights = [for (var odd = 1; odd < 200; odd += 2) odd / 20];

    // when
    final problems = weights.map(SeedLimits.weight.check);

    // then
    expect(problems, everyElement(isA<NotAMultiple>()));
  });

  test('A number that is not finite is a multiple of nothing', () {
    // given
    const limits = NumberLimits(multipleOf: 0.5);

    // when
    final problems = [double.nan, double.infinity].map(limits.check);

    // then
    expect(problems, everyElement(isA<NotAMultiple>()));
  });

  test('A list is a problem below its fewest items and above its most', () {
    // given
    final lists = [
      for (var count = 0; count <= 14; count++)
        [for (var item = 0; item < count; item++) item],
    ];

    // when
    final problems = lists.map(SeedLimits.months.check);

    // then
    expect(problems, [
      isA<TooFew>(),
      for (var count = 1; count <= 12; count++) isNull,
      for (var count = 13; count <= 14; count++) isA<TooMany>(),
    ]);
  });

  test('A map is a problem below its fewest entries and above its most', () {
    // given
    final maps = [
      for (var count = 0; count <= 4; count++)
        {for (var entry = 0; entry < count; entry++) '$entry': entry},
    ];

    // when
    final problems = maps.map(SeedLimits.prices.check);

    // then
    expect(problems, [
      isA<TooFew>(),
      for (var count = 1; count <= 2; count++) isNull,
      for (var count = 3; count <= 4; count++) isA<TooMany>(),
    ]);
  });

  test("A parameter's limits are under its operation's name", () {
    // given
    const count = 51;

    // when
    final problem = ListSeedsLimits.count.check(count);

    // then
    expect(problem, isA<TooLarge>());
  });

  test('A value over its limit is read and written', () {
    // given
    const json = {'name': 'nasturtium'};

    // when
    final seed = Seed.fromJson(json);

    // then
    expect(seed.toJson(), json);
  });

  test('A list of unique items is a set in the order of the answer', () {
    // given
    const json = {
      'name': 'fern',
      'months': [5, 3, 5],
    };

    // when
    final Set<int>? months = Seed.fromJson(json).months;

    // then
    expect(months?.toList(), [5, 3]);
  });

  test('A list without the item it should contain is read and written', () {
    // given
    const json = {
      'name': 'fern',
      'notes': ['shade'],
    };

    // when
    final seed = Seed.fromJson(json);

    // then
    expect(seed.toJson(), json);
  });
}
