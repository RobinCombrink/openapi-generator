# RawApi

`AnonymousRawApi` holds the operations that need no credential, and RawApi has those too.

Method | Request | Description
--- | --- | ---
[`misplacedStyle`](#misplacedstyle) | `GET /misplaced-style` | 
[`noBrackets`](#nobrackets) | `GET /no-brackets` | 
[`readEvents`](#readevents) | `GET /events` | 
[`readMissing`](#readmissing) | `GET /missing` | 
[`sendMixed`](#sendmixed) | `POST /mixed` | 
[`sendXml`](#sendxml) | `POST /xml` | 
[`singleValue`](#singlevalue) | `GET /single-value` | 
[`undefinedStyle`](#undefinedstyle) | `GET /undefined-style` | 
[`xmlParameter`](#xmlparameter) | `GET /content` | 

## misplacedStyle

```dart
ApiCall<void> misplacedStyle({String? row, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`row` | `String` | Optional. This is a `String` sent as given, since the specification does not define the style `matrix` in the query.

Status | Body | Description
--- | --- | ---
204 |  | Done

## noBrackets

```dart
ApiCall<void> noBrackets({String? xNested, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`xNested` | `String` | Optional. This is a `String` sent as given, since the specification does not define how a list or an object inside another is written here.

Status | Body | Description
--- | --- | ---
204 |  | Done

## readEvents

```dart
ApiDownload readEvents({Future<void>? abortTrigger})
```

This is the bytes as they arrive, since the document cannot say what each item of `text/event-stream` is.

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The events

## readMissing

```dart
ApiCall<Object?> readMissing({Future<void>? abortTrigger})
```

The answer is the JSON as it stands, since the document lacks `#/components/schemas/Nowhere`.

Status | Body | Description
--- | --- | ---
200 | `Object?` | Nothing the document has

## sendMixed

```dart
ApiDownload sendMixed(UploadFile body, {Future<void>? abortTrigger})
```

This is the bytes as they arrive, since `multipart/mixed` is not read.

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | 

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The parts

## sendXml

```dart
ApiCall<String> sendXml(String body, {Future<void>? abortTrigger})
```

This is the XML as text, since classes are not read from XML.

Parameter | Type | Description
--- | --- | ---
`body` | `String` | 

Status | Body | Description
--- | --- | ---
200 | `String` | The leaf

## singleValue

```dart
ApiCall<void> singleValue({String? one, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`one` | `String` | Optional. This is a `String` sent as given, since the specification does not define `deepObject` for a single value.

Status | Body | Description
--- | --- | ---
204 |  | Done

## undefinedStyle

```dart
ApiCall<void> undefinedStyle({String? list, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`list` | `String` | Optional. This is a `String` sent as given, since the specification does not define `spaceDelimited` for it.

Status | Body | Description
--- | --- | ---
204 |  | Done

## xmlParameter

```dart
ApiCall<void> xmlParameter({String? filter, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`filter` | `String` | Optional. This is a `String` sent as given, since `application/xml` is not written in a parameter.

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
