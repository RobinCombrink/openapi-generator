# FakeApi

`AnonymousFakeApi` holds the operations that need no credential, and FakeApi has those too.

Method | Request | Description
--- | --- | ---
[`fakeBigDecimalMap`](#fakebigdecimalmap) | `GET /fake/BigDecimalMap` | 
[`fakeHealthGet`](#fakehealthget) | `GET /fake/health` | Health check endpoint
[`fakeHttpSignatureTest`](#fakehttpsignaturetest) | `GET /fake/http-signature-test` | test http signature authentication
[`fakeOuterBooleanSerialize`](#fakeouterbooleanserialize) | `POST /fake/outer/boolean` | 
[`fakeOuterCompositeSerialize`](#fakeoutercompositeserialize) | `POST /fake/outer/composite` | 
[`fakeOuterNumberSerialize`](#fakeouternumberserialize) | `POST /fake/outer/number` | 
[`fakeOuterStringSerialize`](#fakeouterstringserialize) | `POST /fake/outer/string` | 
[`fakePropertyEnumIntegerSerialize`](#fakepropertyenumintegerserialize) | `POST /fake/property/enum-int` | 
[`testAdditionalPropertiesReference`](#testadditionalpropertiesreference) | `POST /fake/additionalProperties-reference` | test referenced additionalProperties
[`testBodyWithBinary`](#testbodywithbinary) | `PUT /fake/body-with-binary` | 
[`testBodyWithFileSchema`](#testbodywithfileschema) | `PUT /fake/body-with-file-schema` | 
[`testBodyWithQueryParams`](#testbodywithqueryparams) | `PUT /fake/body-with-query-params` | 
[`testClientModel`](#testclientmodel) | `PATCH /fake` | To test "client" model
[`testEndpointParameters`](#testendpointparameters) | `POST /fake` | Fake endpoint for testing various parameters 假端點 偽のエンドポイント 가짜 엔드 포인트
[`testEnumParameters`](#testenumparameters) | `GET /fake` | To test enum parameters
[`testGroupParameters`](#testgroupparameters) | `DELETE /fake` | Fake endpoint to test group parameters (optional)
[`testInlineAdditionalProperties`](#testinlineadditionalproperties) | `POST /fake/inline-additionalProperties` | test inline additionalProperties
[`testInlineFreeformAdditionalProperties`](#testinlinefreeformadditionalproperties) | `POST /fake/inline-freeform-additionalProperties` | test inline free-form additionalProperties
[`testJsonFormData`](#testjsonformdata) | `GET /fake/jsonFormData` | test json serialization of form data
[`testNullable`](#testnullable) | `POST /fake/nullable` | test nullable parent property
[`testQueryParameterCollectionFormat`](#testqueryparametercollectionformat) | `PUT /fake/test-query-parameters` | 
[`testStringMapReference`](#teststringmapreference) | `POST /fake/stringMap-reference` | test referenced string map

## fakeBigDecimalMap

```dart
ApiCall<FakeBigDecimalMapResponse> fakeBigDecimalMap({Future<void>? abortTrigger})
```

for Java apache and Java native, test toUrlQueryString for maps with BegDecimal keys

Status | Body | Description
--- | --- | ---
200 | `FakeBigDecimalMapResponse` | successful operation

## fakeHealthGet

```dart
ApiCall<HealthCheckResult> fakeHealthGet({Future<void>? abortTrigger})
```

Health check endpoint

Status | Body | Description
--- | --- | ---
200 | `HealthCheckResult` | The instance started successfully

## fakeHttpSignatureTest

```dart
ApiCall<void> fakeHttpSignatureTest(Pet body, {String? query1, String? header1, Future<void>? abortTrigger})
```

test http signature authentication

Parameter | Type | Description
--- | --- | ---
`query1` | `String` | Optional. query parameter
`header1` | `String` | Optional. header parameter
`body` | `Pet` | Pet object that needs to be added to the store

Status | Body | Description
--- | --- | ---
200 |  | The instance started successfully

## fakeOuterBooleanSerialize

```dart
ApiCall<bool> fakeOuterBooleanSerialize({bool? body, Future<void>? abortTrigger})
```

Test serialization of outer boolean types

Parameter | Type | Description
--- | --- | ---
`body` | `bool` | Optional. Input boolean as post body

Status | Body | Description
--- | --- | ---
200 | `bool` | Output boolean

## fakeOuterCompositeSerialize

```dart
ApiCall<OuterComposite> fakeOuterCompositeSerialize({OuterComposite? body, Future<void>? abortTrigger})
```

Test serialization of object with outer number type

Parameter | Type | Description
--- | --- | ---
`body` | `OuterComposite` | Optional. Input composite as post body

Status | Body | Description
--- | --- | ---
200 | `OuterComposite` | Output composite

## fakeOuterNumberSerialize

```dart
ApiCall<num> fakeOuterNumberSerialize({num? body, Future<void>? abortTrigger})
```

Test serialization of outer number types

Parameter | Type | Description
--- | --- | ---
`body` | `num` | Optional. Input number as post body

Status | Body | Description
--- | --- | ---
200 | `num` | Output number

## fakeOuterStringSerialize

```dart
ApiCall<String> fakeOuterStringSerialize({String? body, Future<void>? abortTrigger})
```

Test serialization of outer string types

Parameter | Type | Description
--- | --- | ---
`body` | `String` | Optional. Input string as post body

Status | Body | Description
--- | --- | ---
200 | `String` | Output string

## fakePropertyEnumIntegerSerialize

```dart
ApiCall<OuterObjectWithEnumProperty> fakePropertyEnumIntegerSerialize(OuterObjectWithEnumProperty body, {Future<void>? abortTrigger})
```

Test serialization of enum (int) properties with examples

Parameter | Type | Description
--- | --- | ---
`body` | `OuterObjectWithEnumProperty` | Input enum (int) as post body

Status | Body | Description
--- | --- | ---
200 | `OuterObjectWithEnumProperty` | Output enum (int)

## testAdditionalPropertiesReference

```dart
ApiCall<void> testAdditionalPropertiesReference(Map<String, Object?> body, {Future<void>? abortTrigger})
```

test referenced additionalProperties

Parameter | Type | Description
--- | --- | ---
`body` | `Map<String, Object?>` | request body

Status | Body | Description
--- | --- | ---
200 |  | successful operation

## testBodyWithBinary

```dart
ApiCall<void> testBodyWithBinary(UploadFile body, {Future<void>? abortTrigger})
```

For this test, the body has to be a binary file.

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | image to upload

Status | Body | Description
--- | --- | ---
200 |  | Success

## testBodyWithFileSchema

```dart
ApiCall<void> testBodyWithFileSchema(FileSchemaTestClass body, {Future<void>? abortTrigger})
```

For this test, the body for this request must reference a schema named `File`.

Parameter | Type | Description
--- | --- | ---
`body` | `FileSchemaTestClass` | 

Status | Body | Description
--- | --- | ---
200 |  | Success

## testBodyWithQueryParams

```dart
ApiCall<void> testBodyWithQueryParams(User body, {required String query, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`query` | `String` | 
`body` | `User` | 

Status | Body | Description
--- | --- | ---
200 |  | Success

## testClientModel

```dart
ApiCall<Client> testClientModel(Client body, {Future<void>? abortTrigger})
```

To test "client" model

Parameter | Type | Description
--- | --- | ---
`body` | `Client` | client model

Status | Body | Description
--- | --- | ---
200 | `Client` | successful operation

## testEndpointParameters

```dart
ApiCall<void> testEndpointParameters({TestEndpointParametersRequest? body, Future<void>? abortTrigger})
```

Fake endpoint for testing various parameters
假端點
偽のエンドポイント
가짜 엔드 포인트

Parameter | Type | Description
--- | --- | ---
`body` | `TestEndpointParametersRequest` | Optional.

Status | Body | Description
--- | --- | ---
400 |  | Invalid username supplied
404 |  | User not found

## testEnumParameters

```dart
ApiCall<void> testEnumParameters({List<TestEnumParametersEnumHeaderStringArray>? enumHeaderStringArray, TestEnumParametersEnumHeaderString? enumHeaderString, List<TestEnumParametersEnumQueryStringArray>? enumQueryStringArray, TestEnumParametersEnumQueryString? enumQueryString, TestEnumParametersEnumQueryInteger? enumQueryInteger, TestEnumParametersEnumQueryDouble? enumQueryDouble, List<EnumClass>? enumQueryModelArray, TestEnumParametersRequest? body, Future<void>? abortTrigger})
```

To test enum parameters

Parameter | Type | Description
--- | --- | ---
`enumHeaderStringArray` | `List<TestEnumParametersEnumHeaderStringArray>` | Optional. Header parameter enum test (string array)
`enumHeaderString` | `TestEnumParametersEnumHeaderString` | Optional. Header parameter enum test (string) The server assumes `-efg` where this is left out.
`enumQueryStringArray` | `List<TestEnumParametersEnumQueryStringArray>` | Optional. Query parameter enum test (string array)
`enumQueryString` | `TestEnumParametersEnumQueryString` | Optional. Query parameter enum test (string) The server assumes `-efg` where this is left out.
`enumQueryInteger` | `TestEnumParametersEnumQueryInteger` | Optional. Query parameter enum test (double)
`enumQueryDouble` | `TestEnumParametersEnumQueryDouble` | Optional. Query parameter enum test (double)
`enumQueryModelArray` | `List<EnumClass>` | Optional.
`body` | `TestEnumParametersRequest` | Optional.

Status | Body | Description
--- | --- | ---
400 |  | Invalid request
404 |  | Not found

## testGroupParameters

```dart
ApiCall<void> testGroupParameters({required int requiredStringGroup, required bool requiredBooleanGroup, required int requiredInt64Group, int? stringGroup, bool? booleanGroup, int? int64Group, Future<void>? abortTrigger})
```

Fake endpoint to test group parameters (optional)

Parameter | Type | Description
--- | --- | ---
`requiredStringGroup` | `int` | Required String in group parameters
`requiredBooleanGroup` | `bool` | Required Boolean in group parameters
`requiredInt64Group` | `int` | Required Integer in group parameters
`stringGroup` | `int` | Optional. String in group parameters
`booleanGroup` | `bool` | Optional. Boolean in group parameters
`int64Group` | `int` | Optional. Integer in group parameters

Status | Body | Description
--- | --- | ---
400 |  | Something wrong

## testInlineAdditionalProperties

```dart
ApiCall<void> testInlineAdditionalProperties(Map<String, String> body, {Future<void>? abortTrigger})
```

test inline additionalProperties

Parameter | Type | Description
--- | --- | ---
`body` | `Map<String, String>` | request body

Status | Body | Description
--- | --- | ---
200 |  | successful operation

## testInlineFreeformAdditionalProperties

```dart
ApiCall<void> testInlineFreeformAdditionalProperties(TestInlineFreeformAdditionalPropertiesRequest body, {Future<void>? abortTrigger})
```

test inline free-form additionalProperties

Parameter | Type | Description
--- | --- | ---
`body` | `TestInlineFreeformAdditionalPropertiesRequest` | request body

Status | Body | Description
--- | --- | ---
200 |  | successful operation

## testJsonFormData

```dart
ApiCall<void> testJsonFormData({TestJsonFormDataRequest? body, Future<void>? abortTrigger})
```

test json serialization of form data

Parameter | Type | Description
--- | --- | ---
`body` | `TestJsonFormDataRequest` | Optional.

Status | Body | Description
--- | --- | ---
200 |  | successful operation

## testNullable

```dart
ApiCall<void> testNullable(ChildWithNullable body, {Future<void>? abortTrigger})
```

test nullable parent property

Parameter | Type | Description
--- | --- | ---
`body` | `ChildWithNullable` | request body

Status | Body | Description
--- | --- | ---
200 |  | successful operation

## testQueryParameterCollectionFormat

```dart
ApiCall<void> testQueryParameterCollectionFormat({required List<String> pipe, required List<String> ioutil, required List<String> http, required List<String> url, required List<String> context, required String allowEmpty, Map<String, String>? language, Future<void>? abortTrigger})
```

To test the collection format in query parameters

Parameter | Type | Description
--- | --- | ---
`pipe` | `List<String>` | 
`ioutil` | `List<String>` | 
`http` | `List<String>` | 
`url` | `List<String>` | 
`context` | `List<String>` | 
`language` | `Map<String, String>` | Optional.
`allowEmpty` | `String` | 

Status | Body | Description
--- | --- | ---
200 |  | Success

## testStringMapReference

```dart
ApiCall<void> testStringMapReference(Map<String, String> body, {Future<void>? abortTrigger})
```

test referenced string map

Parameter | Type | Description
--- | --- | ---
`body` | `Map<String, String>` | request body

Status | Body | Description
--- | --- | ---
200 |  | successful operation

[Back to the README](../README.md)
