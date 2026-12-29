# petstore_fake

This spec is mainly for testing Petstore server and contains fake endpoints, models. Please do not use this for any other purpose. Special characters: " \

A Dart client for version 1.0.0 of the API, written by
[OpenAPI Generator](https://openapi-generator.tech) 7.30.0-SNAPSHOT.

It needs Dart 3.8 or later and no build step.

## Install

```yaml
dependencies:
  petstore_fake:
    git: https://github.com/GIT_USER_ID/GIT_REPO_ID.git
```

## Use

```dart
import 'package:http/http.dart' as http;
import 'package:petstore_fake/petstore_fake.dart';

Future<void> main() async {
  final httpClient = http.Client();
  final client = ApiClient(Server.petstoreServer.uri, httpClient);
  final api = AnotherFakeApi(client);

  final answer = await api.n123testSpecialTags(Client());
  print(answer);

  httpClient.close();
}
```

An operation gives its body, and `response` on the call gives the status and the
headers too. A documented failure throws the operation's own exception, whose
classes a `switch` covers. Every one of them is an `ApiException`.

## Recipes

### Retry

```dart
http.Client retrying(http.Client client) =>
    RetryClient(client, when: (response) => response.statusCode == 503);
```

`RetryClient` is in `package:http/retry.dart`.

### Do not follow redirects

An HTTP client usually follows a redirect unseen, and may send a key along to
another host.

```dart
final class WithoutRedirects extends http.BaseClient {
  WithoutRedirects(this._client);

  final http.Client _client;

  @override
  Future<http.StreamedResponse> send(http.BaseRequest request) =>
      _client.send(request..followRedirects = false);

  @override
  void close() => _client.close();
}
```

### Read what only the HTTP client knows

`rawResponse` is the client's own answer, on a success and on an
`ApiException` alike. This reads the address a followed redirect ended at.

```dart
Future<Uri?> addressAnswering(ApiCall<Object?> call) async =>
    switch ((await call.response).rawResponse) {
      http.BaseResponseWithUrl(:final url) => url,
      _ => null,
    };
```

### Refresh a credential after `401`

A credential's callback is read for every request, so the next request has the
new token. This sends the refused one again too, and calls made at once share
one refresh. The refresh must go through a client of its own: sent through the
client it refreshes, a refused refresh would wait for itself.

```dart
final class Session {
  Session(this.token, this._refresh);

  String token;
  final Future<String> Function() _refresh;
  Future<void>? _refreshing;

  Future<void> refresh() => _refreshing ??= _renew();

  Future<void> _renew() async {
    try {
      token = await _refresh();
    } finally {
      _refreshing = null;
    }
  }
}
```

```dart
http.Client refreshing(http.Client client, Session session) => RetryClient(
  client,
  retries: 1,
  when: (response) => response.statusCode == 401,
  delay: (_) => Duration.zero,
  onRetry: (request, response, _) async {
    await session.refresh();
    request.headers['authorization'] = 'Bearer ${session.token}';
  },
);
```

### Show the progress of an upload

This counts what is read from the file, slightly ahead of what has arrived.

```dart
UploadFile counted(UploadFile file, void Function(int sent) onSent) {
  Stream<List<int>> open() {
    var sent = 0;
    return file.open().map((bytes) {
      onSent(sent += bytes.length);
      return bytes;
    });
  }

  return UploadFile(
    open,
    file.length,
    filename: file.filename,
    contentType: file.contentType,
  );
}
```

## In a browser

- A whole number beyond 2^53 is rounded where an app is compiled to JavaScript.
- An answer's header is missing unless the server lists it in
  `Access-Control-Expose-Headers`.
- A cookie set by code is ignored.
- A file is held in memory while it is sent.

## Operations

Class | Method | Request
--- | --- | ---
[AnotherFakeApi](doc/AnotherFakeApi.md) | `n123testSpecialTags` | `PATCH /another-fake/dummy`
[DefaultApi](doc/DefaultApi.md) | `fooGet` | `GET /foo`
[FakeApi](doc/FakeApi.md) | `fakeBigDecimalMap` | `GET /fake/BigDecimalMap`
[FakeApi](doc/FakeApi.md) | `fakeHealthGet` | `GET /fake/health`
[FakeApi](doc/FakeApi.md) | `fakeHttpSignatureTest` | `GET /fake/http-signature-test`
[FakeApi](doc/FakeApi.md) | `fakeOuterBooleanSerialize` | `POST /fake/outer/boolean`
[FakeApi](doc/FakeApi.md) | `fakeOuterCompositeSerialize` | `POST /fake/outer/composite`
[FakeApi](doc/FakeApi.md) | `fakeOuterNumberSerialize` | `POST /fake/outer/number`
[FakeApi](doc/FakeApi.md) | `fakeOuterStringSerialize` | `POST /fake/outer/string`
[FakeApi](doc/FakeApi.md) | `fakePropertyEnumIntegerSerialize` | `POST /fake/property/enum-int`
[FakeApi](doc/FakeApi.md) | `testAdditionalPropertiesReference` | `POST /fake/additionalProperties-reference`
[FakeApi](doc/FakeApi.md) | `testBodyWithBinary` | `PUT /fake/body-with-binary`
[FakeApi](doc/FakeApi.md) | `testBodyWithFileSchema` | `PUT /fake/body-with-file-schema`
[FakeApi](doc/FakeApi.md) | `testBodyWithQueryParams` | `PUT /fake/body-with-query-params`
[FakeApi](doc/FakeApi.md) | `testClientModel` | `PATCH /fake`
[FakeApi](doc/FakeApi.md) | `testEndpointParameters` | `POST /fake`
[FakeApi](doc/FakeApi.md) | `testEnumParameters` | `GET /fake`
[FakeApi](doc/FakeApi.md) | `testGroupParameters` | `DELETE /fake`
[FakeApi](doc/FakeApi.md) | `testInlineAdditionalProperties` | `POST /fake/inline-additionalProperties`
[FakeApi](doc/FakeApi.md) | `testInlineFreeformAdditionalProperties` | `POST /fake/inline-freeform-additionalProperties`
[FakeApi](doc/FakeApi.md) | `testJsonFormData` | `GET /fake/jsonFormData`
[FakeApi](doc/FakeApi.md) | `testNullable` | `POST /fake/nullable`
[FakeApi](doc/FakeApi.md) | `testQueryParameterCollectionFormat` | `PUT /fake/test-query-parameters`
[FakeApi](doc/FakeApi.md) | `testStringMapReference` | `POST /fake/stringMap-reference`
[FakeClassnameTags123Api](doc/FakeClassnameTags123Api.md) | `testClassname` | `PATCH /fake_classname_test`
[PetApi](doc/PetApi.md) | `addPet` | `POST /pet`
[PetApi](doc/PetApi.md) | `deletePet` | `DELETE /pet/{petId}`
[PetApi](doc/PetApi.md) | `findPetsByStatus` | `GET /pet/findByStatus`
[PetApi](doc/PetApi.md) | `findPetsByTags` | `GET /pet/findByTags`
[PetApi](doc/PetApi.md) | `getPetById` | `GET /pet/{petId}`
[PetApi](doc/PetApi.md) | `updatePet` | `PUT /pet`
[PetApi](doc/PetApi.md) | `updatePetWithForm` | `POST /pet/{petId}`
[PetApi](doc/PetApi.md) | `uploadFile` | `POST /pet/{petId}/uploadImage`
[PetApi](doc/PetApi.md) | `uploadFileWithRequiredFile` | `POST /fake/{petId}/uploadImageWithRequiredFile`
[StoreApi](doc/StoreApi.md) | `deleteOrder` | `DELETE /store/order/{order_id}`
[StoreApi](doc/StoreApi.md) | `getInventory` | `GET /store/inventory`
[StoreApi](doc/StoreApi.md) | `getOrderById` | `GET /store/order/{order_id}`
[StoreApi](doc/StoreApi.md) | `placeOrder` | `POST /store/order`
[UserApi](doc/UserApi.md) | `createUser` | `POST /user`
[UserApi](doc/UserApi.md) | `createUsersWithArrayInput` | `POST /user/createWithArray`
[UserApi](doc/UserApi.md) | `createUsersWithListInput` | `POST /user/createWithList`
[UserApi](doc/UserApi.md) | `deleteUser` | `DELETE /user/{username}`
[UserApi](doc/UserApi.md) | `getUserByName` | `GET /user/{username}`
[UserApi](doc/UserApi.md) | `loginUser` | `GET /user/login`
[UserApi](doc/UserApi.md) | `logoutUser` | `GET /user/logout`
[UserApi](doc/UserApi.md) | `updateUser` | `PUT /user/{username}`

## Models

- [Foo](doc/Foo.md)
- [Order](doc/Order.md)
- [Category](doc/Category.md)
- [User](doc/User.md)
- [Tag](doc/Tag.md)
- [Pet](doc/Pet.md)
- [ApiResponse_](doc/ApiResponse_.md)
- [Return](doc/Return.md)
- [Name](doc/Name.md)
- [Model200Response](doc/Model200Response.md)
- [ClassModel](doc/ClassModel.md)
- [Dog](doc/Dog.md)
- [Cat](doc/Cat.md)
- [Animal](doc/Animal.md)
- [FormatTest](doc/FormatTest.md)
- [EnumClass](doc/EnumClass.md)
- [EnumTest](doc/EnumTest.md)
- [AdditionalPropertiesClass](doc/AdditionalPropertiesClass.md)
- [MixedPropertiesAndAdditionalPropertiesClass](doc/MixedPropertiesAndAdditionalPropertiesClass.md)
- [List_](doc/List_.md)
- [Client](doc/Client.md)
- [ReadOnlyFirst](doc/ReadOnlyFirst.md)
- [HasOnlyReadOnly](doc/HasOnlyReadOnly.md)
- [Capitalization](doc/Capitalization.md)
- [MapTest](doc/MapTest.md)
- [ArrayTest](doc/ArrayTest.md)
- [NumberOnly](doc/NumberOnly.md)
- [ArrayOfNumberOnly](doc/ArrayOfNumberOnly.md)
- [ArrayOfArrayOfNumberOnly](doc/ArrayOfArrayOfNumberOnly.md)
- [EnumArrays](doc/EnumArrays.md)
- [OuterEnum](doc/OuterEnum.md)
- [OuterEnumInteger](doc/OuterEnumInteger.md)
- [OuterEnumDefaultValue](doc/OuterEnumDefaultValue.md)
- [OuterEnumIntegerDefaultValue](doc/OuterEnumIntegerDefaultValue.md)
- [OuterComposite](doc/OuterComposite.md)
- [ParentWithNullable](doc/ParentWithNullable.md)
- [ChildWithNullable](doc/ChildWithNullable.md)
- [FileSchemaTestClass](doc/FileSchemaTestClass.md)
- [File](doc/File.md)
- [SpecialModelName](doc/SpecialModelName.md)
- [HealthCheckResult](doc/HealthCheckResult.md)
- [NullableClass](doc/NullableClass.md)
- [OuterObjectWithEnumProperty](doc/OuterObjectWithEnumProperty.md)
- [DeprecatedObject](doc/DeprecatedObject.md)
- [ObjectWithDeprecatedFields](doc/ObjectWithDeprecatedFields.md)
- [AllOfWithSingleRef](doc/AllOfWithSingleRef.md)
- [SingleRefType](doc/SingleRefType.md)
- [OrderStatus](doc/OrderStatus.md)
- [PetStatus](doc/PetStatus.md)
- [EnumTestEnumString](doc/EnumTestEnumString.md)
- [EnumTestEnumStringRequired](doc/EnumTestEnumStringRequired.md)
- [EnumTestEnumInteger](doc/EnumTestEnumInteger.md)
- [EnumTestEnumNumber](doc/EnumTestEnumNumber.md)
- [MapTestMapOfEnumString](doc/MapTestMapOfEnumString.md)
- [EnumArraysJustSymbol](doc/EnumArraysJustSymbol.md)
- [EnumArraysArrayEnum](doc/EnumArraysArrayEnum.md)
- [ParentWithNullableType](doc/ParentWithNullableType.md)
- [FooGetResponse](doc/FooGetResponse.md)
- [FindPetsByStatusStatus](doc/FindPetsByStatusStatus.md)
- [UpdatePetWithFormRequest](doc/UpdatePetWithFormRequest.md)
- [UploadFileRequest](doc/UploadFileRequest.md)
- [TestEnumParametersEnumHeaderStringArray](doc/TestEnumParametersEnumHeaderStringArray.md)
- [TestEnumParametersEnumHeaderString](doc/TestEnumParametersEnumHeaderString.md)
- [TestEnumParametersEnumQueryStringArray](doc/TestEnumParametersEnumQueryStringArray.md)
- [TestEnumParametersEnumQueryString](doc/TestEnumParametersEnumQueryString.md)
- [TestEnumParametersEnumQueryInteger](doc/TestEnumParametersEnumQueryInteger.md)
- [TestEnumParametersEnumQueryDouble](doc/TestEnumParametersEnumQueryDouble.md)
- [TestEnumParametersRequest](doc/TestEnumParametersRequest.md)
- [TestEnumParametersRequestEnumFormStringArray](doc/TestEnumParametersRequestEnumFormStringArray.md)
- [TestEnumParametersRequestEnumFormString](doc/TestEnumParametersRequestEnumFormString.md)
- [TestEndpointParametersRequest](doc/TestEndpointParametersRequest.md)
- [FakeBigDecimalMapResponse](doc/FakeBigDecimalMapResponse.md)
- [TestJsonFormDataRequest](doc/TestJsonFormDataRequest.md)
- [TestInlineFreeformAdditionalPropertiesRequest](doc/TestInlineFreeformAdditionalPropertiesRequest.md)
- [UploadFileWithRequiredFileRequest](doc/UploadFileWithRequiredFileRequest.md)
