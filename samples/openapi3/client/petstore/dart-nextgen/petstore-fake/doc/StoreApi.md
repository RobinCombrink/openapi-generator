# StoreApi

`AnonymousStoreApi` holds the operations that need no credential, and StoreApi has those too.

Method | Request | Description
--- | --- | ---
[`deleteOrder`](#deleteorder) | `DELETE /store/order/{order_id}` | Delete purchase order by ID
[`getInventory`](#getinventory) | `GET /store/inventory` | Returns pet inventories by status
[`getOrderById`](#getorderbyid) | `GET /store/order/{order_id}` | Find purchase order by ID
[`placeOrder`](#placeorder) | `POST /store/order` | Place an order for a pet

## deleteOrder

```dart
ApiCall<void> deleteOrder(String orderId, {Future<void>? abortTrigger})
```

Delete purchase order by ID

For valid response try integer IDs with value < 1000. Anything above 1000 or nonintegers will generate API errors

Parameter | Type | Description
--- | --- | ---
`orderId` | `String` | ID of the order that needs to be deleted

Status | Body | Description
--- | --- | ---
400 |  | Invalid ID supplied
404 |  | Order not found

## getInventory

```dart
ApiCall<Map<String, int>> getInventory({Future<void>? abortTrigger})
```

Returns pet inventories by status

Returns a map of status codes to quantities

Status | Body | Description
--- | --- | ---
200 | `Map<String, int>` | successful operation

## getOrderById

```dart
ApiCall<Order> getOrderById(int orderId, {Future<void>? abortTrigger})
```

Find purchase order by ID

For valid response try integer IDs with value <= 5 or > 10. Other values will generate exceptions

Parameter | Type | Description
--- | --- | ---
`orderId` | `int` | ID of pet that needs to be fetched

Status | Body | Description
--- | --- | ---
200 | `Order` | successful operation
400 |  | Invalid ID supplied
404 |  | Order not found

## placeOrder

```dart
ApiCall<Order> placeOrder(Order body, {Future<void>? abortTrigger})
```

Place an order for a pet

Parameter | Type | Description
--- | --- | ---
`body` | `Order` | order placed for purchasing the pet

Status | Body | Description
--- | --- | ---
200 | `Order` | successful operation
400 |  | Invalid Order

[Back to the README](../README.md)
