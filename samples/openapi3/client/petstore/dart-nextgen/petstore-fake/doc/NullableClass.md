# NullableClass

Field | Type | Description
--- | --- | ---
`integerProp` | `int?` | Optional.
`numberProp` | `num?` | Optional.
`booleanProp` | `bool?` | Optional.
`stringProp` | `String?` | Optional.
`dateProp` | `DateTime?` | Optional.
`datetimeProp` | `DateTime?` | Optional.
`arrayNullableProp` | `List<Map<String, Object?>>?` | Optional.
`arrayAndItemsNullableProp` | `List<Map<String, Object?>?>?` | Optional.
`arrayItemsNullable` | `List<Map<String, Object?>?>?` | Optional.
`objectNullableProp` | `Map<String, Map<String, Object?>>?` | Optional.
`objectAndItemsNullableProp` | `Map<String, Map<String, Object?>?>?` | Optional.
`objectItemsNullable` | `Map<String, Map<String, Object?>?>?` | Optional.
`additionalProperties` | `Map<String, Map<String, Object?>?>` | The properties the document does not name.

```dart
final value = NullableClass();
```

[Back to the README](../README.md)
