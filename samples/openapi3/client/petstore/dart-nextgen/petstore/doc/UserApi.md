# UserApi

`AnonymousUserApi` holds the operations that need no credential, and UserApi has those too.

Method | Request | Description
--- | --- | ---
[`createUser`](#createuser) | `POST /user` | Create user
[`createUsersWithArrayInput`](#createuserswitharrayinput) | `POST /user/createWithArray` | Creates list of users with given input array
[`createUsersWithListInput`](#createuserswithlistinput) | `POST /user/createWithList` | Creates list of users with given input array
[`deleteUser`](#deleteuser) | `DELETE /user/{username}` | Delete user
[`getUserByName`](#getuserbyname) | `GET /user/{username}` | Get user by user name
[`loginUser`](#loginuser) | `GET /user/login` | Logs user into the system
[`logoutUser`](#logoutuser) | `GET /user/logout` | Logs out current logged in user session
[`updateUser`](#updateuser) | `PUT /user/{username}` | Updated user

## createUser

```dart
ApiCall<void> createUser(User body, {Future<void>? abortTrigger})
```

Create user

This can only be done by the logged in user.

Parameter | Type | Description
--- | --- | ---
`body` | `User` | Created user object

Status | Body | Description
--- | --- | ---
default |  | successful operation

## createUsersWithArrayInput

```dart
ApiCall<void> createUsersWithArrayInput(List<User> body, {Future<void>? abortTrigger})
```

Creates list of users with given input array

Parameter | Type | Description
--- | --- | ---
`body` | `List<User>` | List of user object

Status | Body | Description
--- | --- | ---
default |  | successful operation

## createUsersWithListInput

```dart
ApiCall<void> createUsersWithListInput(List<User> body, {Future<void>? abortTrigger})
```

Creates list of users with given input array

Parameter | Type | Description
--- | --- | ---
`body` | `List<User>` | List of user object

Status | Body | Description
--- | --- | ---
default |  | successful operation

## deleteUser

```dart
ApiCall<void> deleteUser(String username, {Future<void>? abortTrigger})
```

Delete user

This can only be done by the logged in user.

Parameter | Type | Description
--- | --- | ---
`username` | `String` | The name that needs to be deleted

Status | Body | Description
--- | --- | ---
400 |  | Invalid username supplied
404 |  | User not found

## getUserByName

```dart
ApiCall<User> getUserByName(String username, {Future<void>? abortTrigger})
```

Get user by user name

Parameter | Type | Description
--- | --- | ---
`username` | `String` | The name that needs to be fetched. Use user1 for testing.

Status | Body | Description
--- | --- | ---
200 | `User` | successful operation
400 |  | Invalid username supplied
404 |  | User not found

## loginUser

```dart
ApiCall<String> loginUser({required String username, required String password, Future<void>? abortTrigger})
```

Logs user into the system

The `200` answer has the headers `Set-Cookie`, `X-Rate-Limit`, `X-Expires-After`.

Parameter | Type | Description
--- | --- | ---
`username` | `String` | The user name for login
`password` | `String` | The password for login in clear text

Status | Body | Description
--- | --- | ---
200 | `String` | successful operation
400 |  | Invalid username/password supplied

## logoutUser

```dart
ApiCall<void> logoutUser({Future<void>? abortTrigger})
```

Logs out current logged in user session

Status | Body | Description
--- | --- | ---
default |  | successful operation

## updateUser

```dart
ApiCall<void> updateUser(String username, User body, {Future<void>? abortTrigger})
```

Updated user

This can only be done by the logged in user.

Parameter | Type | Description
--- | --- | ---
`username` | `String` | name that need to be deleted
`body` | `User` | Updated user object

Status | Body | Description
--- | --- | ---
400 |  | Invalid user supplied
404 |  | User not found

[Back to the README](../README.md)
