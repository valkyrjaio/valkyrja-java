# The gRPC Application

## Introduction

`io.valkyrja.grpc.application` boots a gRPC application. It builds on the
[application component](../../application/README.md), which holds what the application of
every protocol shares: the base config, the bootstrap sequence, and the provider
hierarchy.

## Entry points

| Class                                                 | Runtime             | Boots     |
| :---------------------------------------------------- | :------------------ | :-------- |
| `io.valkyrja.grpc.application.entry.App`              | One call, or a test | Each call |
| `io.valkyrja.grpc.application.entry.jetty.JettyApp`   | Jetty               | Once      |
| `io.valkyrja.grpc.application.entry.netty.NettyApp`   | Netty               | Once      |
| `io.valkyrja.grpc.application.entry.tomcat.TomcatApp` | Tomcat              | Once      |

`run(config)` of `JettyApp`, `NettyApp` and `TomcatApp` starts the server:

```java
public final class OrdersGrpc {

    public static void main(String[] args) throws Exception {
        new NettyApp().run(new GrpcConfig());
    }
}
```

The build of your application declares what the entry class needs
([The optional adapters](../../application/README.md#the-optional-adapters)):

| Class       | Needs                                                                                                            |
| :---------- | :--------------------------------------------------------------------------------------------------------------- |
| `NettyApp`  | `io.grpc:grpc-netty-shaded`                                                                                      |
| `JettyApp`  | `io.grpc:grpc-servlet-jakarta`, `org.eclipse.jetty:jetty-server` and `org.eclipse.jetty.ee10:jetty-ee10-servlet` |
| `TomcatApp` | `io.grpc:grpc-servlet-jakarta` and `org.apache.tomcat.embed:tomcat-embed-core`                                   |

Warning: `entry.App` holds no `run` method. `handle(config, call)` boots the application and
dispatches one call, and `bootstrap(config)` boots it alone:

```java
ServiceResponseContract response =
        new App().handle(new GrpcConfig(), ServiceCall.unary("/example.Greeter/SayHello", request));
```

## Configuration

`data.contract.GrpcConfigContract` extends `ConfigContract`. It adds `port`,
`maxInboundMessages`, and one list for each gRPC middleware stage.

`data.GrpcConfig` is the record that implements it. The no-argument constructor sets these
defaults:

| Property             | Default                            |
| :------------------- | :--------------------------------- |
| `port`               | `50051`                            |
| `maxInboundMessages` | `1000`                             |
| `providers`          | `GrpcApplicationComponentProvider` |
| Each middleware list | Empty                              |

A `null` for `maxInboundMessages` also gives `GrpcConfigContract.DEFAULT_MAX_INBOUND_MESSAGES`.

The boot binds the config under `GrpcConfigContract` too:

```java
GrpcConfigContract config = container.getSingleton(GrpcConfigContract.class);
```

## The application

`kernel.Valkyrja` implements `kernel.contract.ApplicationContract`. The boot binds it
under the shared contract and under this one.

A component provider with gRPC routes implements
`provider.contract.ComponentProviderContract`, which extends the shared contract.

Warning: a gRPC application reads the routes of these providers only. It ignores the
`getGrpcProviders` of a provider that implements the shared contract alone, and it reports
no error.

`provider.GrpcApplicationComponentProvider` loads the application component, and the gRPC
middleware, routing and server components.

## Persistent workers

`entry.abstract_.WorkerApp` boots once, and it serves each call on a child container. Extend
it for a runtime of your own:

```java
ApplicationContract app = entry.bootstrap(config);
ContainerData data = (ContainerData) app.getContainer().getData();

// For each call:
entry.dispatch(app, data, call, response -> writeToWire(response));
```

`dispatchStreaming()` serves a bidirectional call, and it writes through an outbound stream.
A child application, `kernel.ChildApplication`, belongs to each call. The child container
binds it under both contracts.
