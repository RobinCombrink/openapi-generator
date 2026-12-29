# PlantsApi

Method | Request | Description
--- | --- | ---
[`getPlant`](#getplant) | `GET /plants/{id}` | 
[`patchPlant`](#patchplant) | `PATCH /plants/{id}` | 

## getPlant

```dart
ApiCall<Plant> getPlant(PlantId id, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `PlantId` | 

Status | Body | Description
--- | --- | ---
200 | `Plant` | OK

## patchPlant

```dart
ApiCall<void> patchPlant(PlantId id, PlantPatch body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`id` | `PlantId` | 
`body` | `PlantPatch` | 

Status | Body | Description
--- | --- | ---
204 |  | Changed

[Back to the README](../README.md)
