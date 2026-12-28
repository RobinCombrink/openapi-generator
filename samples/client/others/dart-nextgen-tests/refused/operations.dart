import 'package:failures/failures.dart' as failures;
import 'package:response_headers/response_headers.dart' as headers;
import 'package:security/security.dart' as security;
import 'package:servers/servers.dart' as servers;
import 'package:several_bodies/several_bodies.dart' as bodies;

// refused: non_exhaustive_switch_expression
String failureLeftOut(failures.GetBedException failure) => switch (failure) {
  failures.GetBedNotFound() => 'not found',
};

void bodyThatIsNotDescribed(failures.GetBedGone failure) {
  // refused: undefined_getter
  failure.body.detail;
}

void credentialLeftOut(security.ApiClient client) {
  // refused: not_enough_positional_arguments
  security.AdminApi(client);
}

void credentialOfAnother(security.ApiClient client) {
  security.AdminApi(
    client,
    // refused: argument_type_not_assignable
    security.UserToken(() => 'u'),
  );
}

void privateOperationWithoutACredential(security.AnonymousUserApi api) {
  // refused: undefined_method
  api.logout();
}

void keyForACertificate() {
  // refused: new_with_undefined_constructor_default
  security.Certificate(() => 'k');
}

void addressLeftOut(Object client) {
  // refused: not_enough_positional_arguments
  servers.ApiClient();
}

void regionNotListed() {
  servers.Server.regionalUri(
    // refused: undefined_enum_constant
    region: servers.ServerRegion.moon,
  );
}

Future<void> headerMisspelled(headers.UsersApi users) async {
  final response = await users.getUser('u').response;
  // refused: undefined_getter
  response.headers.xRateLimitRemainng;
}

Future<void> nothingReadAsABody(bodies.BodiesApi api) async {
  // refused: unchecked_use_of_nullable_value
  (await api.uprootPlant()).name;
}

// refused: non_exhaustive_switch_expression
String successLeftOut(bodies.CreateReportSuccess answer) => switch (answer) {
  bodies.CreateReportOk() => 'done',
};
