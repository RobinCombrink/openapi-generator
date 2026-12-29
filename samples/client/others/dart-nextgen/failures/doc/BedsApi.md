# BedsApi

Method | Request | Description
--- | --- | ---
[`deleteBed`](#deletebed) | `DELETE /beds/{id}` | 
[`getBed`](#getbed) | `GET /beds/{id}` | 
[`getLatest`](#getlatest) | `GET /latest` | 
[`rentBed`](#rentbed) | `POST /beds/{id}` | 

## deleteBed

```dart
ApiCall<void> deleteBed(String id, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
204 |  | Gone
404 | `Fault` | No such bed
409 | `Fault` | In use

## getBed

```dart
ApiCall<Bed> getBed(String id, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
200 | `Bed` | The bed
404 | `Fault` | No such bed
410 |  | Dug over

## getLatest

```dart
ApiCall<Bed> getLatest({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Bed` | The bed
303 |  | The bed is elsewhere

## rentBed

```dart
ApiCall<Bed> rentBed(String id, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
200 | `Bed` | The bed
402 | `Fault` | Not paid
4XX |  | Refused
default | `Fault` | Anything else

[Back to the README](../README.md)
