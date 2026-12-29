# UsersApi

Method | Request | Description
--- | --- | ---
[`addUser`](#adduser) | `POST /users` | 
[`replaceUser`](#replaceuser) | `PUT /users` | 

## addUser

```dart
ApiCall<User> addUser(UserRequest body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `UserRequest` | 

Status | Body | Description
--- | --- | ---
200 | `User` | The user

## replaceUser

```dart
ApiCall<Team> replaceUser(TeamRequest body, {@Deprecated('The API marks this as deprecated.') bool? dryRun, Future<void>? abortTrigger})
```

Use `addUser` instead.

Parameter | Type | Description
--- | --- | ---
`dryRun` | `bool` | Optional.
`body` | `TeamRequest` | 

Status | Body | Description
--- | --- | ---
200 | `Team` | The team

[Back to the README](../README.md)
