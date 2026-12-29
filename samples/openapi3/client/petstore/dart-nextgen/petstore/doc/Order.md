# Order

An order for a pets from the pet store

Field | Type | Description
--- | --- | ---
`id` | `int?` | Optional. Rounded beyond 2^53 where an app is compiled to JavaScript.
`petId` | `int?` | Optional. Rounded beyond 2^53 where an app is compiled to JavaScript.
`quantity` | `int?` | Optional.
`shipDate` | `DateTime?` | Optional.
`status` | `OrderStatus?` | Optional. Order Status
`complete` | `bool` | Optional, `false` where left out.

```dart
final value = Order();
```

[Back to the README](../README.md)
