# Seed

Field | Type | Description
--- | --- | ---
`name` | `String` | 
`code` | `String?` | Optional.
`weight` | `num?` | Optional.
`huge` | `int?` | Optional.
`months` | `Set<int>?` | Optional.
`notes` | `List<String>?` | Optional. The list must contain an item like `{"type":"string","pattern":"sun"}`, which is not checked.
`prices` | `Map<String, num>?` | Optional.

```dart
final value = Seed(name: 'text');
```

[Back to the README](../README.md)
