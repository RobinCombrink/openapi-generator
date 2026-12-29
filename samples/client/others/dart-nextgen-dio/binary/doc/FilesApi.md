# FilesApi

Method | Request | Description
--- | --- | ---
[`getEvents`](#getevents) | `GET /events` | 
[`getOld`](#getold) | `GET /old` | 
[`getReport`](#getreport) | `GET /report` | 
[`getScan`](#getscan) | `GET /scan` | 
[`putImage`](#putimage) | `PUT /image` | 
[`putPicture`](#putpicture) | `PUT /picture` | 

## getEvents

```dart
ApiDownload getEvents({Future<void>? abortTrigger})
```

This is the bytes as they arrive, since the document cannot say what each item of `text/event-stream` is.

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | Events

## getOld

```dart
ApiDownload getOld({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The file

## getReport

```dart
ApiDownload getReport({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Uint8List` | The report
404 | `Fault` | No report

## getScan

```dart
ApiCall<GetScanSuccess> getScan({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Fault` | The scan is not ready
206 | `Uint8List` | The scan

## putImage

```dart
ApiCall<void> putImage(UploadFile body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | 

Status | Body | Description
--- | --- | ---
204 |  | Stored

## putPicture

```dart
ApiCall<void> putPicture(UploadFile body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `UploadFile` | 

Status | Body | Description
--- | --- | ---
204 |  | Stored

[Back to the README](../README.md)
