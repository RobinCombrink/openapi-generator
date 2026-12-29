# BodiesApi

Method | Request | Description
--- | --- | ---
[`createReport`](#createreport) | `POST /report` | 
[`getCommit`](#getcommit) | `GET /commit` | 
[`getCommitAsDiff`](#getcommitasdiff) | `GET /commit` | 
[`savePlant`](#saveplant) | `PUT /plants` | 
[`upload`](#upload) | `POST /upload` | 
[`uprootPlant`](#uprootplant) | `DELETE /plants` | 

## createReport

```dart
ApiCall<CreateReportSuccess> createReport({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Report` | Done
202 | `Queued` | Queued
409 |  | Already running

## getCommit

```dart
ApiCall<Commit> getCommit({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Commit` | The commit
404 | `Queued` | No commit

## getCommitAsDiff

```dart
ApiCall<String> getCommitAsDiff({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Commit` | The commit
404 | `Queued` | No commit

## savePlant

```dart
ApiCall<Plant> savePlant({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `Plant` | Edited
201 | `Plant` | Stored

## upload

```dart
ApiCall<void> upload(Upload body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `Upload` | 

Status | Body | Description
--- | --- | ---
204 |  | Stored

## uprootPlant

```dart
ApiCall<Plant?> uprootPlant({Future<void>? abortTrigger})
```

Gives `null` where the answer is `204`.

Status | Body | Description
--- | --- | ---
201 | `Plant` | What was left
204 |  | Nothing left

[Back to the README](../README.md)
