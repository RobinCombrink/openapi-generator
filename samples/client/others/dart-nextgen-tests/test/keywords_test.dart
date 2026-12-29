import 'dart:typed_data';

import 'package:keywords/keywords.dart';
import 'package:test/test.dart';

void main() {
  test('A fixed value is filled in', () {
    // given
    const trigger = Trigger(branch: 'main');

    // when
    final json = trigger.toJson();

    // then
    expect(json, {'event': 'manual', 'branch': 'main'});
  });

  test('Another value than the fixed one is read and kept', () {
    // given
    const json = {'event': 'nightly', 'branch': 'main'};

    // when
    final changed = Trigger.fromJson(json).copyWith(branch: 'next');

    // then
    expect(changed.event, 'nightly');
    expect(changed.toJson(), {'event': 'nightly', 'branch': 'next'});
  });

  test('An optional property with one value is an enum', () {
    // given
    const json = {'event': 'manual', 'branch': 'main', 'mode': 'fast'};

    // when
    final trigger = Trigger.fromJson(json);

    // then
    expect(trigger.mode, TriggerMode.fast);
  });

  test('Text or a number is a member for each', () {
    // given
    const json = [
      {'value': 'dry'},
      {'value': 7},
    ];

    // when
    final values = [for (final one in json) Reading.fromJson(one).value];

    // then
    expect(values, const [ReadingValueString('dry'), ReadingValueInteger(7)]);
  });

  test('A list of positions is a record without what follows them', () {
    // given
    const json = {
      'point': [4.5, 52, 'x'],
    };

    // when
    final point = Reading.fromJson(json).point;

    // then
    expect(point, (4.5, 52));
  });

  test('A position that is not required may be missing', () {
    // given
    const json = {
      'partial': ['a'],
    };

    // when
    final reading = Reading.fromJson(json);

    // then
    expect(reading.partial, ('a', null));
    expect(reading.toJson(), json);
  });

  test('A position that is not required is read where it is given', () {
    // given
    const json = {
      'partial': ['a', 2],
    };

    // when
    final reading = Reading.fromJson(json);

    // then
    expect(reading.partial, ('a', 2));
    expect(reading.toJson(), json);
  });

  test('A list without a required position is refused', () {
    // given
    const json = {
      'point': [4.5],
    };

    // when
    Reading read() => Reading.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test('Text in base64 is bytes and is sent back as the same text', () {
    // given
    const json = {'picture': 'AQID'};

    // when
    final reading = Reading.fromJson(json);

    // then
    expect(reading.picture, Uint8List.fromList([1, 2, 3]));
    expect(reading.toJson(), json);
  });

  test('A map whose keys are listed has an enum for its key', () {
    // given
    const json = {
      'shares': {'red': 1},
    };

    // when
    final reading = Reading.fromJson(json);

    // then
    expect(reading.shares, {ReadingSharesKey.red: 1});
    expect(reading.toJson(), json);
  });

  test('A map with patterns has the type they share', () {
    // given
    const json = {
      'sizes': {'x-a': 1, 'y-b': 2},
    };

    // when
    final Map<String, int>? sizes = Reading.fromJson(json).sizes;

    // then
    expect(sizes, {'x-a': 1, 'y-b': 2});
  });

  test('A rule between fields is not checked', () {
    // given
    const payment = Payment(card: '1');

    // when
    final json = payment.toJson();

    // then
    expect(json, {'card': '1'});
  });
}
