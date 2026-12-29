import 'dart:convert';

import 'package:models/models.dart';
import 'package:models_options/models_options.dart' as options;
import 'package:test/test.dart';

Matcher failsAt(String type, String path) => throwsA(
  isA<JsonMismatch>()
      .having((mismatch) => mismatch.type, 'type', type)
      .having((mismatch) => mismatch.path, 'path', path),
);

void main() {
  const plant = {'id': 'fern', 'growth': 'grown'};

  test('A date and time that does not exist is refused', () {
    // given
    const moments = [
      '2024-02-30T10:00:00Z',
      '2024-13-01T00:00:00Z',
      '2024-01-01T25:00:00Z',
      '2024-01-01T10:61:00Z',
    ];

    // when
    Plant read(String moment) =>
        Plant.fromJson({...plant, 'wateredAt': moment});

    // then
    for (final moment in moments) {
      expect(() => read(moment), throwsFormatException, reason: moment);
    }
    expect(
      read('2024-02-29T23:59:60.5+02:00').wateredAt,
      DateTime.utc(2024, 2, 29, 22, 0, 0, 500),
    );
  });

  test('A date and time is read whichever case its letters have', () {
    // given
    const moments = [
      '2024-03-10T08:30:00Z',
      '2024-03-10t08:30:00z',
      '2024-03-10t10:30:00+02:00',
    ];

    for (final moment in moments) {
      // when
      final read = Plant.fromJson({...plant, 'wateredAt': moment});

      // then
      expect(read.wateredAt, DateTime.utc(2024, 3, 10, 8, 30), reason: moment);
    }
  });

  test('A date, a time and bytes the document fixes are filled in', () {
    // given
    const garden = 'north';

    // when
    final opening = Opening(garden: garden);

    // then
    expect(opening.toJson(), {
      'garden': 'north',
      'day': '2024-03-01',
      'at': '2024-03-01T08:00:00Z',
      'seal': 'AQI=',
    });
  });

  test('A fixed date the server changed is read and sent back', () {
    // given
    const json = {
      'garden': 'north',
      'day': 'tomorrow',
      'at': '2024-03-01T08:00:00Z',
      'seal': 'AQI=',
    };

    // when
    final opening = Opening.fromJson(json);

    // then
    expect(opening.toJson(), json);
  });

  test('A whole number too large for an integer is refused', () {
    // given
    final json = jsonDecode('{"row": 9223372036854775808}');

    // when
    Bed read() => Bed.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test('Two models read from the same map of objects are equal', () {
    // given
    const json = {
      ...plant,
      'bedsByName': {
        'north': {'row': 1},
      },
    };

    // when
    final one = Plant.fromJson(json);
    final other = Plant.fromJson(json);

    // then
    expect(one, other);
    expect(one.hashCode, other.hashCode);
    expect(one.toJson(), json);
  });

  test('Models whose lists differ are not equal', () {
    // given
    const one = Plant(id: 'fern', growth: Growth.grown, beds: [Bed(row: 1)]);
    const other = Plant(id: 'fern', growth: Growth.grown, beds: [Bed(row: 2)]);

    // when
    final areEqual = one == other;

    // then
    expect(areEqual, isFalse);
  });

  test('An optional field left empty is left out of the JSON', () {
    // given
    const value = Plant(id: 'fern', growth: Growth.grown);

    // when
    final json = value.toJson();

    // then
    expect(json, plant);
  });

  test('A patch leaves out a field that is absent', () {
    // given
    const patch = PlantPatch();

    // when
    final json = patch.toJson();

    // then
    expect(json, isEmpty);
  });

  test('A patch sends null for a field present without a value', () {
    // given
    const patch = PlantPatch(
      note: Present(null),
      care: CarePatch(litres: Present(null)),
    );

    // when
    final json = patch.toJson();

    // then
    expect(json, {
      'note': null,
      'care': {'litres': null},
    });
  });

  test('A patch read from null is present without a value', () {
    // given
    const json = {'note': null};

    // when
    final patch = PlantPatch.fromJson(json);

    // then
    expect(patch, const PlantPatch(note: Present(null)));
  });

  test('Two patches with equal new values are equal', () {
    // given
    const json = {
      'care': {'litres': 2},
    };

    // when
    final one = PlantPatch.fromJson(json);
    final other = PlantPatch.fromJson(json);

    // then
    expect(one, other);
    expect(one.hashCode, other.hashCode);
  });

  test('A wrong type deep in the JSON is named by its path', () {
    // given
    const json = {
      ...plant,
      'beds': [
        {'row': 1},
        {'row': 'two'},
      ],
    };

    // when
    Plant read() => Plant.fromJson(json);

    // then
    expect(read, failsAt('Plant', '.beds[1].row'));
  });

  test('A missing required field is named', () {
    // given
    const json = {'growth': 'grown'};

    // when
    Plant read() => Plant.fromJson(json);

    // then
    expect(read, failsAt('Plant', '.id'));
  });

  test('null in an optional field that is not nullable is refused', () {
    // given
    const json = {...plant, 'note': null};

    // when
    Plant read() => Plant.fromJson(json);

    // then
    expect(read, failsAt('Plant', '.note'));
  });

  test('A date is written as the day it was read', () {
    // given
    const json = {...plant, 'planted': '2024-03-10'};

    // when
    final value = Plant.fromJson(json);

    // then
    expect(value.planted, DateTime(2024, 3, 10));
    expect(value.toJson(), json);
  });

  test('A time is sent in UTC', () {
    // given
    final local = DateTime.utc(2024, 3, 10, 12).toLocal();
    final value = Plant(id: 'fern', growth: Growth.grown, wateredAt: local);

    // when
    final json = value.toJson();

    // then
    expect(json['wateredAt'], '2024-03-10T12:00:00.000Z');
  });

  test('A whole number is read where a fraction is described', () {
    // given
    const json = {...plant, 'height': 3};

    // when
    final value = Plant.fromJson(json);

    // then
    expect(value.height, 3.0);
  });

  test('An integer written with a fraction of zero is read', () {
    // given
    const json = {'row': 1.0};

    // when
    final bed = Bed.fromJson(json);

    // then
    expect(bed.row, 1);
  });

  test('A number no integer can hold is refused', () {
    // given
    const json = {'row': double.infinity};

    // when
    Bed read() => Bed.fromJson(json);

    // then
    expect(read, failsAt('Bed', '.row'));
  });

  test('A schema allowing anything is kept as it stands', () {
    // given
    const json = {
      ...plant,
      'anything': [1, 'two'],
    };

    // when
    final value = Plant.fromJson(json);

    // then
    expect(value.toJson(), json);
  });

  test('An enum value the document does not list is refused', () {
    // given
    const json = 'wilted';

    // when
    Growth read() => Growth.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test(
    'With enumUnknownDefaultCase an unlisted value is the unknown member',
    () {
      // given
      const json = 'wilted';

      // when
      final growth = options.Growth.fromJson(json);

      // then
      expect(growth, options.Growth.unknownDefaultOpenApi);
      expect(growth.toJson(), 'unknown_default_open_api');
    },
  );

  test('With enumUnknownDefaultCase a listed value still picks the member', () {
    // given
    const json = {'fill': 'water'};

    // when
    final tray = options.Tray.fromJson(json);

    // then
    expect(tray, const options.Bowl(fill: options.BowlFill.water));
  });

  test('Undeclared properties are kept where the schema declares them', () {
    // given
    const json = {'name': 'fern', 'colour': 'green'};

    // when
    final labels = Labels.fromJson(json);

    // then
    expect(labels.additionalProperties, {'colour': 'green'});
    expect(labels.toJson(), json);
  });

  test('Undeclared properties are refused where the schema forbids them', () {
    // given
    const json = {'name': 'fern', 'colour': 'green'};

    // when
    Strict read() => Strict.fromJson(json);

    // then
    expect(read, failsAt('Strict', '.colour'));
  });

  test('Undeclared properties are ignored where the schema says nothing', () {
    // given
    const json = {'name': 'fern', 'colour': 'green'};

    // when
    final loose = Loose.fromJson(json);

    // then
    expect(loose.toJson(), {'name': 'fern'});
  });

  test('With useExtensionTypes a named string has a type of its own', () {
    // given
    const json = {'id': 'fern', 'growth': 'grown'};

    // when
    final value = options.Plant.fromJson(json);

    // then
    expect(value.id, const options.PlantId('fern'));
  });

  test('With patchOnly off every optional nullable field can send null', () {
    // given
    const patch = options.PlantPatch(note: options.Present(null));

    // when
    final json = patch.toJson();

    // then
    expect(json, {'note': null});
  });

  test('copyWith changes one field and can clear another', () {
    // given
    const value = Plant(id: 'fern', growth: Growth.seedling, note: 'dry');

    // when
    final changed = value.copyWith(
      growth: Growth.grown,
      note: const Present(null),
    );

    // then
    expect(changed, const Plant(id: 'fern', growth: Growth.grown));
  });
}
