# UserRequest

Field | Type | Description
--- | --- | ---
`name` | `String` | 
`password` | `String` | 
`language` | `String` | Optional, `'en'` where left out.
`nickname` | `String?` | Optional. The server assumes `none` where this is left out.

```dart
final value = UserRequest(name: 'text', password: 'text');
```

[Back to the README](../README.md)
