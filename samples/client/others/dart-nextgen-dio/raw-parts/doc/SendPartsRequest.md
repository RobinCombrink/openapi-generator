# SendPartsRequest

Field | Type | Description
--- | --- | ---
`name` | `String?` | Optional.
`leaf` | `String?` | Optional. This is a `String` sent as given, since classes are not written as XML.
`leaves` | `List<String>?` | Optional. This is a `String` sent as given, since classes are not written as `text/plain`.
`sheet` | `UploadFile?` | Optional. This is an `UploadFile` sent as given, since `application/yaml` is not written.

```dart
final value = SendPartsRequest();
```

[Back to the README](../README.md)
