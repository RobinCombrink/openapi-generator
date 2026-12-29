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

  test('A text over its limit is a problem holding the limit', () {
    // given
    const name = 'nasturtium';

    // when
    final problem = SeedLimits.name.check(name);

    // then
    expect(
      problem,
      isA<TooLong>().having((problem) => problem.maxLength, 'maxLength', 5),
    );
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

  test('A number is checked against each of its limits', () {
    // given
    const weights = [0, 0.3, 0.35, 10.1];

    // when
    final problems = [
      for (final weight in weights) SeedLimits.weight.check(weight),
    ];

    // then
    expect(problems, [
      isA<TooSmall>(),
      isNull,
      isA<NotAMultiple>(),
      isA<TooLarge>(),
    ]);
  });

  test('A number that is not finite is a multiple of nothing', () {
    // given
    const limits = NumberLimits(multipleOf: 0.5);

    // when
    final problems = [double.nan, double.infinity].map(limits.check);

    // then
    expect(problems, everyElement(isA<NotAMultiple>()));
  });

  test('A list and a map are checked by how much they hold', () {
    // given
    const months = <int>{};
    const prices = {'a': 1, 'b': 2, 'c': 3};

    // when
    final problems = [
      SeedLimits.months.check(months),
      SeedLimits.prices.check(prices),
    ];

    // then
    expect(problems, [isA<TooFew>(), isA<TooMany>()]);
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
