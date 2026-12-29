# PhotosApi

Method | Request | Description
--- | --- | ---
[`addPhoto`](#addphoto) | `POST /photos` | 

## addPhoto

```dart
ApiCall<void> addPhoto(AddPhotoRequest body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `AddPhotoRequest` | The part `caption` is sent without `X-Language`, since RFC 7578 allows no such header in a form.

Status | Body | Description
--- | --- | ---
204 |  | Stored
503 |  | Busy

[Back to the README](../README.md)
