# HeadersApi

Method | Request | Description
--- | --- | ---
[`sendHeaders`](#sendheaders) | `GET /headers` | 

## sendHeaders

```dart
ApiCall<void> sendHeaders({required String? owner, String? ifMatch, List<String>? xTags, Colour? xColour, String? xFilter, String? theme, Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`ifMatch` | `String?` | Optional.
`xTags` | `List<String>` | Optional.
`xColour` | `Colour` | Optional.
`xFilter` | `String` | Optional. This is a `String` sent as given, since the specification does not define how a list or an object inside another is written here.
`theme` | `String` | Optional. A browser ignores a cookie set by code.
`owner` | `String?` | 

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
