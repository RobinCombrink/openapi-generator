# PlantsApi

Method | Request | Description
--- | --- | ---
[`listPlants`](#listplants) | `GET /plants` | 
[`uploadFile`](#uploadfile) | `POST /files` | 

## listPlants

```dart
ApiCall<void> listPlants({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
204 |  | Done

## uploadFile

```dart
ApiCall<void> uploadFile({Future<void>? abortTrigger})
```

Has a server of its own, `https://files.example.com`.

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
