# UserApi

`AnonymousUserApi` holds the operations that need no credential, and UserApi has those too.

Method | Request | Description
--- | --- | ---
[`getFeed`](#getfeed) | `GET /feed` | 
[`login`](#login) | `POST /login` | 
[`logout`](#logout) | `POST /logout` | 

## getFeed

```dart
ApiCall<void> getFeed({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
204 |  | Done

## login

```dart
ApiCall<void> login({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
204 |  | Done

## logout

```dart
ApiCall<void> logout({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
