# Plant

Field | Type | Description
--- | --- | ---
`id` | `PlantId` | 
`seed` | `SeedId?` | Optional.
`growth` | `Growth` | 
`note` | `String?` | Optional.
`height` | `double?` | Optional.
`planted` | `DateTime?` | Optional.
`wateredAt` | `DateTime?` | Optional.
`beds` | `List<Bed>?` | Optional.
`bedsByName` | `Map<String, Bed>?` | Optional.
`anything` | `Object?` | Optional.

```dart
final value = Plant(id: PlantId('text'), growth: Growth.seedling);
```

[Back to the README](../README.md)
