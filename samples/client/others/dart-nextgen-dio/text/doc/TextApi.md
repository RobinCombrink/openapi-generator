# TextApi

Method | Request | Description
--- | --- | ---
[`addAny`](#addany) | `POST /any` | 
[`addUser`](#adduser) | `POST /scim` | 
[`getFeed`](#getfeed) | `GET /feed` | 
[`getMotto`](#getmotto) | `GET /motto` | 
[`getName`](#getname) | `GET /name` | 
[`putName`](#putname) | `PUT /name` | 

## addAny

```dart
ApiCall<User> addAny(User body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `User` | 

Status | Body | Description
--- | --- | ---
200 | `User` | The user

## addUser

```dart
ApiCall<User> addUser(User body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `User` | 

Status | Body | Description
--- | --- | ---
200 | `User` | The user

## getFeed

```dart
ApiCall<String> getFeed({Future<void>? abortTrigger})
```

This is the XML as text, since classes are not read from XML.

Status | Body | Description
--- | --- | ---
200 | `String` | The feed

## getMotto

```dart
ApiCall<String> getMotto({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `String` | The motto

## getName

```dart
ApiCall<String> getName({Future<void>? abortTrigger})
```

Status | Body | Description
--- | --- | ---
200 | `String` | The name

## putName

```dart
ApiCall<void> putName(String body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `String` | 

Status | Body | Description
--- | --- | ---
204 |  | Changed

[Back to the README](../README.md)
