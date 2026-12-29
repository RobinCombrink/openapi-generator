import 'package:all_of/all_of.dart' as all_of;
import 'package:any_of/any_of.dart' as any_of;
import 'package:directions/directions.dart' as directions;
import 'package:keywords/keywords.dart' as keywords;
import 'package:limits/limits.dart' as limits;
import 'package:models/models.dart' as models;
import 'package:models_options/models_options.dart' as options;
import 'package:one_of/one_of.dart' as one_of;

void requiredFieldLeftOut() {
  // refused: missing_required_argument
  models.Bed();
}

// refused: non_exhaustive_switch_expression
String unionMemberLeftOut(one_of.Reminder reminder) => switch (reminder) {
  one_of.Mail() => 'mail',
};

// refused: non_exhaustive_switch_expression
String familyParentLeftOut(all_of.Tool tool) => switch (tool) {
  all_of.Saw() => 'saw',
  all_of.Rake() => 'rake',
};

void parentWithoutATag() {
  // refused: new_with_undefined_constructor_default
  all_of.Tool(kind: 'spade', name: 'new');
}

void contactThatIsNothing() {
  // refused: new_with_undefined_constructor_default
  any_of.Contact();
}

// refused: non_exhaustive_switch_expression
String typeLeftOut(keywords.ReadingValue value) => switch (value) {
  keywords.ReadingValueString() => 'text',
};

void fixedValueGiven() {
  keywords.Trigger(
    // refused: undefined_named_parameter
    event: 'nightly',
    branch: 'main',
  );
}

void positionTooMany() {
  keywords.Reading(
    // refused: argument_type_not_assignable
    point: (4.5, 52, 'x'),
  );
}

void keyNotListed() {
  keywords.Reading(
    // refused: undefined_enum_constant
    shares: {keywords.ReadingSharesKey.green: 1},
  );
}

// refused: non_exhaustive_switch_expression
String problemLeftOut(limits.LimitProblem problem) => switch (problem) {
  limits.TooLong() => 'too long',
};

void wrongId(options.SeedId seed) {
  options.Plant(
    // refused: argument_type_not_assignable
    id: seed,
    growth: options.Growth.grown,
  );
}

void readOnlySent() {
  directions.UserRequest(
    // refused: undefined_named_parameter
    id: '7',
    name: 'Ada',
    password: 'secret',
  );
}

void writeOnlyRead(directions.User user) {
  // refused: undefined_getter
  user.password;
  // refused: missing_required_argument
  user.toRequest();
}

void deprecatedField(directions.Team read) {
  const team = directions.Team(
    name: 'North',
    code: 'N',
    // refused: deprecated_member_use
    motto: 'Grow',
  );
  // refused: deprecated_member_use
  read.code;
  // refused: deprecated_member_use
  read.motto;
}
