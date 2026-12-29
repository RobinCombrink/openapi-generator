# SubscriptionsApi

Method | Request | Description
--- | --- | ---
[`subscribe`](#subscribe) | `POST /subscriptions` | 

## subscribe

```dart
ApiCall<void> subscribe(Subscription body, {Future<void>? abortTrigger})
```

The service answers later with the callback `jobDone`, a `JobDone`, sent to `{$request.body#/url}`.

Parameter | Type | Description
--- | --- | ---
`body` | `Subscription` | 

Status | Body | Description
--- | --- | ---
204 |  | Subscribed

[Back to the README](../README.md)
