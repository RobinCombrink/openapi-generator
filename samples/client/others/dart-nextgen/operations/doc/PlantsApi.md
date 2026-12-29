# PlantsApi

Method | Request | Description
--- | --- | ---
[`deletePlant`](#deleteplant) | `DELETE /plants/{id}` | 
[`getPlant`](#getplant) | `GET /plants/{id}` | Reads one plant.
[`replacePlant`](#replaceplant) | `PUT /plants/{id}` | 

## deletePlant

```dart
ApiCall<void> deletePlant(String id, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
204 |  | Gone

## getPlant

```dart
ApiCall<Plant> getPlant(String id, {Future<void>? abortTrigger})
```

Reads one plant.

Parameter | Type | Description
--- | --- | ---
`id` | `String` | 

Status | Body | Description
--- | --- | ---
200 | `Plant` | The plant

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
