# AddPhotoRequest

Field | Type | Description
--- | --- | ---
`photo` | `UploadFile` | 
`caption` | `String?` | Optional.
`place` | `Place?` | Optional.
`tags` | `List<String>?` | Optional.
`sheet` | `Place?` | Optional.

```dart
final value = AddPhotoRequest(photo: UploadFile.bytes([1, 2, 3]));
```

[Back to the README](../README.md)
