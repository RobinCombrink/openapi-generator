# TestEndpointParametersRequest

Field | Type | Description
--- | --- | ---
`integer` | `int?` | Optional. None
`int32` | `int?` | Optional. None
`int64` | `int?` | Optional. None  Rounded beyond 2^53 where an app is compiled to JavaScript.
`number` | `num` | None
`float` | `double?` | Optional. None
`double_` | `double` | None
`string` | `String?` | Optional. None
`patternWithoutDelimiter` | `String` | None
`byte` | `Uint8List` | None
`binary` | `String?` | Optional. None
`date` | `DateTime?` | Optional. None
`dateTime` | `DateTime?` | Optional. None
`password` | `String?` | Optional. None
`callback` | `String?` | Optional. None

```dart
final value = TestEndpointParametersRequest(number: 1, double_: 1.5, patternWithoutDelimiter: 'text', byte: Uint8List.fromList([1, 2, 3]));
```

[Back to the README](../README.md)
