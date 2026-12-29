# UsersApi

Method | Request | Description
--- | --- | ---
[`getUser`](#getuser) | `GET /users/{id}` | 
[`getUserAddress`](#getuseraddress) | `GET /addresses/{userId}` | 

## getUser

```dart
ApiCall<User> getUser(String id, {Future<void>? abortTrigger})
```

The `200` answer has the headers `ETag`, `X-RateLimit-Remaining`.

The `429` answer has the headers `Retry-After`.

Leads to [UsersApi.getUserAddress], with `userId` from `$response.body#/uuid`. Where the user lives.

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
200 | `User` | The user
429 | `User` | Too many calls

## getUserAddress

```dart
ApiCall<void> getUserAddress(String userId, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`userId` | `String` | 

Status | Body | Description
--- | --- | ---
204 |  | None

[Back to the README](../README.md)
