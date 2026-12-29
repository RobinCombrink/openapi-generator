# EnumTest

Field | Type | Description
--- | --- | ---
`enumString` | `EnumTestEnumString?` | Optional.
`enumStringRequired` | `EnumTestEnumStringRequired` | 
`enumInteger` | `EnumTestEnumInteger?` | Optional.
`enumNumber` | `EnumTestEnumNumber?` | Optional.
`outerEnum` | `OuterEnum?` | Optional.
`outerEnumInteger` | `OuterEnumInteger?` | Optional.
`outerEnumDefaultValue` | `OuterEnumDefaultValue` | Optional, `OuterEnumDefaultValue.placed` where left out.
`outerEnumIntegerDefaultValue` | `OuterEnumIntegerDefaultValue` | Optional, `OuterEnumIntegerDefaultValue.number0` where left out.

```dart
final value = EnumTest(enumStringRequired: EnumTestEnumStringRequired.upper);
```

[Back to the README](../README.md)
