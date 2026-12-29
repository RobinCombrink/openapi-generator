# StylesApi

Method | Request | Description
--- | --- | ---
[`sendLabel`](#sendlabel) | `GET /label/{one}{list}{listExploded}{object}{objectExploded}` | 
[`sendMatrix`](#sendmatrix) | `GET /matrix/{one}{list}{listExploded}{object}{objectExploded}` | 
[`sendSimple`](#sendsimple) | `GET /simple/{simple}/{simpleExploded}` | 

## sendLabel

```dart
ApiCall<void> sendLabel(String one, List<String> list, List<String> listExploded, Colour object, Colour objectExploded, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`one` | `String` | 
`list` | `List<String>` | 
`listExploded` | `List<String>` | 
`object` | `Colour` | 
`objectExploded` | `Colour` | 

Status | Body | Description
--- | --- | ---
204 |  | Done

## sendMatrix

```dart
ApiCall<void> sendMatrix(String one, List<String> list, List<String> listExploded, Colour object, Colour objectExploded, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`one` | `String` | 
`list` | `List<String>` | 
`listExploded` | `List<String>` | 
`object` | `Colour` | 
`objectExploded` | `Colour` | 

Status | Body | Description
--- | --- | ---
204 |  | Done

## sendSimple

```dart
ApiCall<void> sendSimple(Colour simple, Colour simpleExploded, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`simple` | `Colour` | 
`simpleExploded` | `Colour` | 

Status | Body | Description
--- | --- | ---
204 |  | Done

[Back to the README](../README.md)
