# Plant

Field | Type | Description
--- | --- | ---
`id` | `String` | 
`seed` | `String?` | Optional.
`growth` | `Growth` | 
`note` | `String?` | Optional.
`height` | `double?` | Optional.
`planted` | `DateTime?` | Optional.
`wateredAt` | `DateTime?` | Optional.
`beds` | `List<Bed>?` | Optional.
`bedsByName` | `Map<String, Bed>?` | Optional.
`anything` | `Object?` | Optional.

```dart
final value = Plant(id: 'text', growth: Growth.seedling);
```

[Back to the README](../README.md)
