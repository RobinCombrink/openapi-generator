# Leaf

Field | Type | Description
--- | --- | ---
`name` | `String?` | Optional.
`next` | `Object?` | Optional. This is the JSON as it stands, since `$dynamicRef` is not supported.
`both` | `Object?` | Optional. This is the JSON as it stands, since its `allOf` combines schemas no Dart class can.
`odd` | `Object?` | Optional. This is the JSON as it stands, since the document gives a type that does not exist.
`choice` | `Object?` | Optional. This is the JSON as it stands, since it gives fields to a choice that is not always an object.

```dart
final value = Leaf();
```

[Back to the README](../README.md)
