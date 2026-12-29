# RawApi

`AnonymousRawApi` holds the operations that need no credential, and RawApi has those too.

Method | Request | Description
--- | --- | ---
[`misplacedStyle`](#misplacedstyle) | `GET /misplaced-style` | 
[`noBrackets`](#nobrackets) | `GET /no-brackets` | 
[`readEvents`](#readevents) | `GET /events` | 
[`readOdd`](#readodd) | `GET /odd` | 
[`sendMixed`](#sendmixed) | `POST /mixed` | 
[`sendParts`](#sendparts) | `POST /parts` | 
[`sendText`](#sendtext) | `POST /text` | 
[`sendXml`](#sendxml) | `POST /xml` | 
[`sendYaml`](#sendyaml) | `POST /yaml` | 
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

## readOdd

```dart
ApiCall<Object?> readOdd({Future<void>? abortTrigger})
```

The answer is the JSON as it stands, since the document gives a type that does not exist.

Status | Body | Description
--- | --- | ---
200 | `Object?` | A type that does not exist

## sendMixed

```dart
ApiDownload sendMixed(UploadFile body, {Future<void>? abortTrigger})
```

This is the bytes as they arrive, since `multipart/mixed` is not read.

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | This is an `UploadFile` sent as given, since `multipart/mixed` is not written.

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The parts

## sendParts

```dart
ApiCall<void> sendParts(SendPartsRequest body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `SendPartsRequest` | 

Status | Body | Description
--- | --- | ---
204 |  | Done

## sendText

```dart
ApiCall<String> sendText(String body, {Future<void>? abortTrigger})
```

This is the text as it arrives, since classes are not read from `text/plain`.

Parameter | Type | Description
--- | --- | ---
`body` | `String` | This is a `String` sent as given, since classes are not written as `text/plain`.

Status | Body | Description
--- | --- | ---
200 | `String` | The leaf

## sendXml

```dart
ApiCall<String> sendXml(String body, {Future<void>? abortTrigger})
```

This is the XML as text, since classes are not read from XML.

Parameter | Type | Description
--- | --- | ---
`body` | `String` | This is a `String` sent as given, since classes are not written as XML.

Status | Body | Description
--- | --- | ---
200 | `String` | The leaf

## sendYaml

```dart
ApiDownload sendYaml(UploadFile body, {Future<void>? abortTrigger})
```

This is the bytes as they arrive, since `application/yaml` is not read.

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | This is an `UploadFile` sent as given, since `application/yaml` is not written.

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The leaf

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
