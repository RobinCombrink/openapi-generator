# AdminApi

Method | Request | Description
--- | --- | ---
[`replacePlant`](#replaceplant) | `PUT /plants/{id}` | 

## replacePlant

```dart
ApiCall<Plant> replacePlant(String id, Plant body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 
`body` | `Plant` | 

Status | Body | Description
--- | --- | ---
200 | `Plant` | The plant
409 |  | Changed meanwhile

[Back to the README](../README.md)
