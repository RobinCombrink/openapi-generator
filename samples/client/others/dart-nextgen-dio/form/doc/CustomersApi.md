# CustomersApi

Method | Request | Description
--- | --- | ---
[`addCustomer`](#addcustomer) | `POST /customers` | 
[`addNestedCustomer`](#addnestedcustomer) | `POST /customers/nested` | 

## addCustomer

```dart
ApiCall<void> addCustomer(Customer body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `Customer` | 

Status | Body | Description
--- | --- | ---
204 |  | Added

## addNestedCustomer

```dart
ApiCall<void> addNestedCustomer(Customer body, {Future<void>? abortTrigger})
```

Parameter | Type | Description
--- | --- | ---
`body` | `Customer` | 

Status | Body | Description
--- | --- | ---
204 |  | Added

[Back to the README](../README.md)
