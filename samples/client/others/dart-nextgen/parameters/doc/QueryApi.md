# QueryApi

Method | Request | Description
--- | --- | ---
[`sendQuery`](#sendquery) | `GET /query` | 

## sendQuery

```dart
ApiCall<void> sendQuery({String? text, List<String>? tags, List<String>? joined, List<String>? spaced, List<String>? piped, Colour? spacedColour, Colour? pipedColour, String? joinedText, Colour? colour, Colour? joinedColour, Colour? deep, List<Line>? lines, DateTime? day, DateTime? moment, Line? filter, String? path, num? ratio, int? limit, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`text` | `String` | Optional.
`tags` | `List<String>` | Optional.
`joined` | `List<String>` | Optional.
`spaced` | `List<String>` | Optional.
`piped` | `List<String>` | Optional.
`spacedColour` | `Colour` | Optional.
`pipedColour` | `Colour` | Optional.
`joinedText` | `String` | Optional.
`colour` | `Colour` | Optional.
`joinedColour` | `Colour` | Optional.
`deep` | `Colour` | Optional.
`lines` | `List<Line>` | Optional.
`day` | `DateTime` | Optional.
`moment` | `DateTime` | Optional.
`filter` | `Line` | Optional.
`path` | `String` | Optional. `&` and `#` in it change the address unless the app escapes them, and a server may read `+` as a space.
`ratio` | `num` | Optional.
`limit` | `int` | Optional. The server assumes `20` where this is left out.

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
