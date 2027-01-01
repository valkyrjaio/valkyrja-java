# Upgrade Guide

What to change in an application when it moves to the next major version. The
newest version comes first.

## From 26 to 27

### Before You Start

Upgrade the application to the latest version 26 release first. This guide starts
from that release.

### Grpc

#### `ServiceHandlerContract` renames `sending()` to `send()`

| Version 26                                       | Version 27                                    |
| :----------------------------------------------- | :-------------------------------------------- |
| `ServiceHandlerContract.sending(call, response)` | `ServiceHandlerContract.send(call, response)` |

This change affects an application that does one of these:

- It calls `sending()` on a service handler, such as in its own server adapter.
- It has its own implementation of `ServiceHandlerContract`.
- It extends `ServiceHandler` and overrides `sending()`.

Rename each call and each method. The parameters and the return type do not
change:

```java
// Before
ServiceResponseContract response = handler.sending(call, handler.handle(call));

// After
ServiceResponseContract response = handler.send(call, handler.handle(call));
```

```java
// Before
public class AppServiceHandler extends ServiceHandler {

    // The constructor does not change.

    @Override
    public ServiceResponseContract sending(
            ServiceCallContract call, ServiceResponseContract response) {
        return super.sending(call, response);
    }
}

// After
public class AppServiceHandler extends ServiceHandler {

    // The constructor does not change.

    @Override
    public ServiceResponseContract send(
            ServiceCallContract call, ServiceResponseContract response) {
        return super.send(call, response);
    }
}
```

`SendingResponseHandlerContract` and the `SendingResponse` middleware keep their
names.

### Validation

#### `ValidatorContract` renames `validateRules()` to `isValid()`

| Version 26                          | Version 27                    |
| :---------------------------------- | :---------------------------- |
| `ValidatorContract.validateRules()` | `ValidatorContract.isValid()` |

This change affects an application that calls `validateRules()`, or that has a class
that implements `ValidatorContract`. A lambda for the contract changes nothing.

Rename each call and each method:

```java
// Before
if (!struct.validate(request).validateRules()) {
    return errorResponse;
}

// After
if (!struct.validate(request).isValid()) {
    return errorResponse;
}
```
