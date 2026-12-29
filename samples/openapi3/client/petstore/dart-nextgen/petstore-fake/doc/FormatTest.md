# FormatTest

Field | Type | Description
--- | --- | ---
`integer` | `int?` | Optional.
`int32` | `int?` | Optional.
`int64` | `int?` | Optional. Rounded beyond 2^53 where an app is compiled to JavaScript.
`number` | `num` | 
`float` | `double?` | Optional.
`double_` | `double?` | Optional.
`decimal` | `String?` | Optional.
`string` | `String?` | Optional.
`byte` | `Uint8List` | 
`binary` | `String?` | Optional.
`date` | `DateTime` | 
`dateTime` | `DateTime?` | Optional.
`uuid` | `String?` | Optional.
`password` | `String` | 
`patternWithDigits` | `String?` | Optional. A string that is a 10 digit number. Can have leading zeros.
`patternWithDigitsAndDelimiter` | `String?` | Optional. A string starting with 'image_' (case insensitive) and one to three digits following i.e. Image_01.

```dart
final value = FormatTest(number: 1, byte: Uint8List.fromList([1, 2, 3]), date: DateTime(2024, 1, 31), password: 'text');
```

[Back to the README](../README.md)
