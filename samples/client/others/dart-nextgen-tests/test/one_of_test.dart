import 'package:one_of/one_of.dart';
import 'package:one_of_unknown/one_of_unknown.dart' as unknown;
import 'package:test/test.dart';

void main() {
  test('Text in a union with an object is a wrapper holding it', () {
    // given
    const json = 'abc';

    // when
    final value = TextOrMail.fromJson(json);

    // then
    expect(value, const TextOrMailString('abc'));
    expect(value.toJson(), json);
  });

  test('An object in a union with text is its own class', () {
    // given
    const json = {'kind': 'mail', 'address': 'a@example.com'};

    // when
    final value = TextOrMail.fromJson(json);

    // then
    expect(value, const Mail(address: 'a@example.com'));
    expect(value.toJson(), json);
  });

  test('A discriminator picks the member', () {
    // given
    const json = {'kind': 'push', 'device': 'phone'};

    // when
    final reminder = Reminder.fromJson(json);

    // then
    expect(reminder, const Push(device: 'phone'));
    expect(reminder.toJson(), json);
  });

  test('A member schema is found by its own name too', () {
    // given
    const json = {'kind': 'Push', 'device': 'phone'};

    // when
    final reminder = Reminder.fromJson(json);

    // then
    expect(reminder, const Push(device: 'phone'));
  });

  test('A failure names the field missing from the member picked', () {
    // given
    const json = {'state': 'running', 'message': 'on'};

    // when
    Watering read() => Watering.fromJson(json);

    // then
    expect(
      read,
      throwsA(
        isA<FormatException>().having(
          (exception) => exception.message,
          'message',
          allOf(contains('WateringRunning'), contains('since')),
        ),
      ),
    );
  });

  test('JSON fitting two members that nothing tells apart is refused', () {
    // given
    const json = {'room': 'hall', 'field': 'north'};

    // when
    Place read() => Place.fromJson(json);

    // then
    expect(
      read,
      throwsA(
        isA<FormatException>().having(
          (exception) => exception.message,
          'message',
          allOf(contains('Indoor'), contains('Outdoor')),
        ),
      ),
    );
  });

  test('JSON fitting no member is refused', () {
    // given
    const json = {'roof': true};

    // when
    Place read() => Place.fromJson(json);

    // then
    expect(
      read,
      throwsA(
        isA<FormatException>().having(
          (exception) => exception.message,
          'message',
          'Place: fits none of Indoor, Outdoor',
        ),
      ),
    );
  });

  test('An unlisted discriminator is refused', () {
    // given
    const json = {'kind': 'pigeon', 'loft': 3};

    // when
    Reminder read() => Reminder.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test('With oneOfUnknownDefaultCase an unlisted discriminator is kept', () {
    // given
    const json = {'kind': 'pigeon', 'loft': 3};

    // when
    final reminder = unknown.Reminder.fromJson(json);

    // then
    expect(reminder, isA<unknown.ReminderUnknown>());
    expect(reminder.toJson(), json);
  });

  test('With oneOfUnknownDefaultCase an unlisted fixed value is kept', () {
    // given
    const json = {'state': 'paused', 'message': 'rain'};

    // when
    final watering = unknown.Watering.fromJson(json);

    // then
    expect(watering, isA<unknown.WateringUnknown>());
    expect(watering.message, 'rain');
    expect(watering.toJson(), json);
  });

  test('An unknown member lacking what every member requires is refused', () {
    // given
    const json = {'state': 'paused'};

    // when
    unknown.Watering read() => unknown.Watering.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test('A member only wrapping an object has the fields of that object', () {
    // given
    const json = {
      'fixed': {'low': 30, 'high': 0},
    };

    // when
    final goal = Goal.fromJson(json);

    // then
    expect(goal, const GoalFixed(low: 30, high: 0));
    expect(goal.toJson(), json);
  });

  test('A field every member requires is readable on the union', () {
    // given
    const Watering watering = WateringDone(message: 'wet', litres: 2);

    // when
    final message = watering.message;

    // then
    expect(message, 'wet');
  });

  test('A choice of one schema and null is that schema, nullable', () {
    // given
    const json = {'mail': null};

    // when
    final Mail? mail = Holder.fromJson(json).mail;

    // then
    expect(mail, isNull);
  });
}
