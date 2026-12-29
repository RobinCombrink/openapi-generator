# PetApi

Method | Request | Description
--- | --- | ---
[`addPet`](#addpet) | `POST /pet` | Add a new pet to the store
[`deletePet`](#deletepet) | `DELETE /pet/{petId}` | Deletes a pet
[`findPetsByStatus`](#findpetsbystatus) | `GET /pet/findByStatus` | Finds Pets by status
[`findPetsByTags`](#findpetsbytags) | `GET /pet/findByTags` | Finds Pets by tags
[`getPetById`](#getpetbyid) | `GET /pet/{petId}` | Find pet by ID
[`updatePet`](#updatepet) | `PUT /pet` | Update an existing pet
[`updatePetWithForm`](#updatepetwithform) | `POST /pet/{petId}` | Updates a pet in the store with form data
[`uploadFile`](#uploadfile) | `POST /pet/{petId}/uploadImage` | uploads an image
[`uploadFileWithRequiredFile`](#uploadfilewithrequiredfile) | `POST /fake/{petId}/uploadImageWithRequiredFile` | uploads an image (required)

## addPet

```dart
ApiCall<void> addPet(Pet body, {Future<void>? abortTrigger})
```

Add a new pet to the store

Has a server of its own, `http://petstore.swagger.io/v2`.

Parameter | Type | Description
--- | --- | ---
`body` | `Pet` | Pet object that needs to be added to the store

Status | Body | Description
--- | --- | ---
200 |  | Successful operation
405 |  | Invalid input

## deletePet

```dart
ApiCall<void> deletePet(int petId, {String? apiKey, Future<void>? abortTrigger})
```

Deletes a pet

Parameter | Type | Description
--- | --- | ---
`petId` | `int` | Pet id to delete
`apiKey` | `String` | Optional.

Status | Body | Description
--- | --- | ---
200 |  | Successful operation
400 |  | Invalid pet value

## findPetsByStatus

```dart
ApiCall<List<Pet>> findPetsByStatus({@Deprecated('The API marks this as deprecated.') required List<FindPetsByStatusStatus> status, Future<void>? abortTrigger})
```

Finds Pets by status

Multiple status values can be provided with comma separated strings

Parameter | Type | Description
--- | --- | ---
`status` | `List<FindPetsByStatusStatus>` | Status values that need to be considered for filter

Status | Body | Description
--- | --- | ---
200 | `List<Pet>` | successful operation
400 |  | Invalid status value

## findPetsByTags

```dart
ApiCall<Set<Pet>> findPetsByTags({required Set<String> tags, Future<void>? abortTrigger})
```

Finds Pets by tags

Multiple tags can be provided with comma separated strings. Use tag1, tag2, tag3 for testing.

Parameter | Type | Description
--- | --- | ---
`tags` | `Set<String>` | Tags to filter by

Status | Body | Description
--- | --- | ---
200 | `Set<Pet>` | successful operation
400 |  | Invalid tag value

## getPetById

```dart
ApiCall<Pet> getPetById(int petId, {Future<void>? abortTrigger})
```

Find pet by ID

Returns a single pet

Parameter | Type | Description
--- | --- | ---
`petId` | `int` | ID of pet to return

Status | Body | Description
--- | --- | ---
200 | `Pet` | successful operation
400 |  | Invalid ID supplied
404 |  | Pet not found

## updatePet

```dart
ApiCall<void> updatePet(Pet body, {Future<void>? abortTrigger})
```

Update an existing pet

Has a server of its own, `http://petstore.swagger.io/v2`.

Parameter | Type | Description
--- | --- | ---
`body` | `Pet` | Pet object that needs to be added to the store

Status | Body | Description
--- | --- | ---
200 |  | Successful operation
400 |  | Invalid ID supplied
404 |  | Pet not found
405 |  | Validation exception

## updatePetWithForm

```dart
ApiCall<void> updatePetWithForm(int petId, {UpdatePetWithFormRequest? body, Future<void>? abortTrigger})
```

Updates a pet in the store with form data

Parameter | Type | Description
--- | --- | ---
`petId` | `int` | ID of pet that needs to be updated
`body` | `UpdatePetWithFormRequest` | Optional.

Status | Body | Description
--- | --- | ---
200 |  | Successful operation
405 |  | Invalid input

## uploadFile

```dart
ApiCall<ApiResponse_> uploadFile(int petId, {UploadFileRequest? body, Future<void>? abortTrigger})
```

uploads an image

Parameter | Type | Description
--- | --- | ---
`petId` | `int` | ID of pet to update
`body` | `UploadFileRequest` | Optional.

Status | Body | Description
--- | --- | ---
200 | `ApiResponse_` | successful operation

## uploadFileWithRequiredFile

```dart
ApiCall<ApiResponse_> uploadFileWithRequiredFile(int petId, {UploadFileWithRequiredFileRequest? body, Future<void>? abortTrigger})
```

uploads an image (required)

Parameter | Type | Description
--- | --- | ---
`petId` | `int` | ID of pet to update
`body` | `UploadFileWithRequiredFileRequest` | Optional.

Status | Body | Description
--- | --- | ---
200 | `ApiResponse_` | successful operation

[Back to the README](../README.md)
