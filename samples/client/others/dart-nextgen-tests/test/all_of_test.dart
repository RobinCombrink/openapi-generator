import 'package:all_of/all_of.dart';
import 'package:test/test.dart';

String nameOf(Tool tool) => tool.name;

void main() {
  test('A child is accepted as its parent and writes its own tag', () {
    // given
    const saw = Saw(name: 'old', teeth: 40);

    // when
    final name = nameOf(saw);

    // then
    expect(name, 'old');
    expect(saw.toJson(), {'kind': 'saw', 'name': 'old', 'teeth': 40});
  });

  test('A family is read as the kind the tag names', () {
    // given
    const json = {'kind': 'chainsaw', 'name': 'loud', 'teeth': 60, 'power': 2};

    // when
    final tool = Tool.fromJson(json);

    // then
    expect(tool, const Chainsaw(name: 'loud', teeth: 60, power: 2));
  });

  test('A child of a child is accepted wherever the middle one is', () {
    // given
    const Tool tool = Chainsaw(name: 'loud', teeth: 60, power: 2);

    // when
    final kind = switch (tool) {
      Rake() => 'rake',
      Saw() => 'saw',
      Tool() => 'other',
    };

    // then
    expect(kind, 'saw');
  });

  test('A kind the package does not know is the class the answer promises', () {
    // given
    const json = {'kind': 'laser_saw', 'name': 'new', 'teeth': 0};

    // when
    final listed = Shed.fromJson(const {
      'tools': [json],
    }).tools.single;
    final promised = Saw.fromJson(json);

    // then
    expect(listed.runtimeType, Tool);
    expect(listed.toJson(), {'kind': 'laser_saw', 'name': 'new'});
    expect(promised.runtimeType, Saw);
    expect(promised.toJson(), json);
  });

  test('A combined class implements the schema it names', () {
    // given
    const listed = ListedPerson(id: '7', name: 'Ada', age: 36);

    // when
    final Person person = listed;

    // then
    expect(person.age, 36);
    expect(listed.toJson(), {'name': 'Ada', 'age': 36, 'id': '7'});
  });

  test('A combined class never equals the class it implements', () {
    // given
    const Person listed = ListedPerson(id: '7', name: 'Ada');

    // when
    final areEqual = listed == const Person(name: 'Ada');

    // then
    expect(areEqual, isFalse);
  });

  test('A union with fields of its own has them on every member', () {
    // given
    const json = {'id': '7', 'email': 'a@example.com'};

    // when
    final contact = Contact.fromJson(json);

    // then
    expect(contact.id, '7');
    expect(contact, isA<Email>());
    expect(contact.toJson(), json);
  });

  test('Only the objects of a mixed choice have its fields', () {
    // given
    const json = {'id': '7', 'email': 'a@example.com'};

    // when
    final caretaker = Caretaker.fromJson(json);

    // then
    expect(caretaker, const CaretakerEmail(id: '7', email: 'a@example.com'));
    expect(caretaker.toJson(), json);
  });

  test('What is no object in a mixed choice is read and written as it is', () {
    // given
    const text = 'call the office';
    const list = ['desk', 'shed'];

    // when
    final asText = Caretaker.fromJson(text);
    final asList = Caretaker.fromJson(list);

    // then
    expect(asText, const CaretakerString(text));
    expect(asText.toJson(), text);
    expect(asList, const CaretakerList(list));
    expect(asList.toJson(), list);
  });

  test(
    'An object of a mixed choice without a field all must have is refused',
    () {
      // given
      const json = {'email': 'a@example.com'};

      // when
      Caretaker read() => Caretaker.fromJson(json);

      // then
      expect(read, throwsFormatException);
    },
  );

  test('A field declared with another type keeps the class apart', () {
    // given
    const json = {'name': 'Ada', 'age': 'unknown'};

    // when
    final person = AgelessPerson.fromJson(json);

    // then
    expect(person.age, 'unknown');
    expect(person, isNot(isA<Person>()));
  });

  test('A description beside a reference makes no class', () {
    // given
    const json = {
      'tools': <Object?>[],
      'favourite': {'kind': 'saw', 'name': 'old', 'teeth': 40},
    };

    // when
    final Saw? favourite = Shed.fromJson(json).favourite;

    // then
    expect(favourite, const Saw(name: 'old', teeth: 40));
  });
}
