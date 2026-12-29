import 'package:any_of/any_of.dart';
import 'package:any_of_as_one_of/any_of_as_one_of.dart' as one_of;
import 'package:test/test.dart';

void main() {
  test('A discriminator settles a choice whose JSON fits both', () {
    // given
    const json = {'kind': 'Email', 'email': 'a@example.com', 'phone': '1'};

    // when
    final value = Tagged.fromJson(json);

    // then
    expect(switch (value) {
      Email() => 'email',
      Phone() => 'phone',
    }, 'email');
  });

  test('A contact that is both has both views and is written back whole', () {
    // given
    const json = {'email': 'a@example.com', 'phone': '1'};

    // when
    final contact = Contact.fromJson(json);

    // then
    expect(contact.mailbox, const Mailbox(email: 'a@example.com'));
    expect(contact.line, const Line(phone: '1', email: 'a@example.com'));
    expect(contact.toJson(), json);
  });

  test('A contact fitting one member has one view', () {
    // given
    const json = {'email': 'a@example.com'};

    // when
    final contact = Contact.fromJson(json);

    // then
    expect(contact.line, isNull);
    expect(contact, Contact.mailbox(const Mailbox(email: 'a@example.com')));
  });

  test('A contact fitting no member is refused', () {
    // given
    const json = {'fax': '1'};

    // when
    Contact read() => Contact.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });

  test('Views giving one property two values are not written', () {
    // given
    final contact = Contact.mailbox(
      const Mailbox(email: 'a@example.com'),
      line: const Line(phone: '1', email: 'b@example.com'),
    );

    // when
    void write() => contact.toJson();

    // then
    expect(
      write,
      throwsA(
        predicate(
          (error) =>
              '$error'.contains('email') &&
              '$error'.contains('a@example.com') &&
              '$error'.contains('b@example.com'),
        ),
      ),
    );
  });

  test('Text beside overlapping objects is a member of its own', () {
    // given
    const json = 'by post';

    // when
    final value = TextOrContact.fromJson(json);

    // then
    expect(value.toJson(), json);
  });

  test('Known values and any other text is a String', () {
    // given
    const json = {'plan': 'trial'};

    // when
    final String? plan = Member.fromJson(json).plan;

    // then
    expect(plan, 'trial');
  });

  test('A choice of one schema and null is that schema, nullable', () {
    // given
    const json = {'mailbox': null};

    // when
    final Mailbox? mailbox = Member.fromJson(json).mailbox;

    // then
    expect(mailbox, isNull);
  });

  test('With useOneOfForAnyOf the only member that fits is the value', () {
    // given
    const json = {'phone': '1'};

    // when
    final contact = one_of.Contact.fromJson(json);

    // then
    expect(contact, const one_of.Line(phone: '1'));
  });

  test('With useOneOfForAnyOf JSON fitting both members is refused', () {
    // given
    const json = {'email': 'a@example.com', 'phone': '1'};

    // when
    one_of.Contact read() => one_of.Contact.fromJson(json);

    // then
    expect(read, throwsFormatException);
  });
}
