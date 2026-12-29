# Pet

A pet for sale in the pet store

Field | Type | Description
--- | --- | ---
`id` | `int?` | Optional. Rounded beyond 2^53 where an app is compiled to JavaScript.
`category` | `Category?` | Optional. A category for a pet
`name` | `String` | 
`photoUrls` | `List<String>` | 
`tags` | `List<Tag>?` | Optional.
`status` | `PetStatus?` | Optional. Deprecated. pet status in the store

```dart
final value = Pet(name: 'text', photoUrls: ['text']);
```

[Back to the README](../README.md)
