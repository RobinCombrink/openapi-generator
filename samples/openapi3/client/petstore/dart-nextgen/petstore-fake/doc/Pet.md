# Pet

Field | Type | Description
--- | --- | ---
`id` | `int?` | Optional. Rounded beyond 2^53 where an app is compiled to JavaScript.
`category` | `Category?` | Optional.
`name` | `String` | 
`photoUrls` | `Set<String>` | 
`tags` | `List<Tag>?` | Optional.
`status` | `PetStatus?` | Optional. pet status in the store

```dart
final value = Pet(name: 'text', photoUrls: {'text'});
```

[Back to the README](../README.md)
