# The Application

## Introduction

The application component holds the entry points, the configuration, the
component provider tree, and the directory helper. It starts the framework, and
it holds the container that every other component resolves from.

This document covers each part.

- [Entry points](#entry-points) — the class that starts one protocol.
- [Configuration](#configuration) — the config contracts and their defaults.
- [The bootstrap sequence](#the-bootstrap-sequence) — what `App.start` does.
- [The provider hierarchy](#the-provider-hierarchy) — how a component loads.
- [Persistent workers](#persistent-workers) — the boot-once runtimes.
- [Directories](#directories) — the path helper.
- [Framework information](#framework-information) — the version constants.

## Entry points

An entry class starts one protocol. The framework groups an entry by its
runtime, and the protocol is the name of the class.

| Class                                                    | Runtime              | Boots        |
| :------------------------------------------------------- | :------------------- | :----------- |
| `io.valkyrja.application.entry.Http`                     | CGI, or a servlet    | Each request |
| `io.valkyrja.application.entry.Cli`                      | The command line     | Once         |
| `io.valkyrja.application.entry.Grpc`                     | One call, or a test  | Each call    |
| `io.valkyrja.application.entry.exchange.ExchangeHttp`    | The JDK `HttpServer` | Once         |
| `io.valkyrja.application.entry.exchange.ExchangeCgiHttp` | The JDK `HttpServer` | Each request |
| `io.valkyrja.application.entry.jetty.JettyHttp`          | Jetty                | Once         |
| `io.valkyrja.application.entry.jetty.JettyGrpc`          | Jetty                | Once         |
| `io.valkyrja.application.entry.netty.NettyHttp`          | Netty                | Once         |
| `io.valkyrja.application.entry.netty.NettyGrpc`          | Netty                | Once         |
| `io.valkyrja.application.entry.tomcat.TomcatHttp`        | Tomcat               | Once         |
| `io.valkyrja.application.entry.tomcat.TomcatGrpc`        | Tomcat               | Once         |

Each entry class holds static methods that take the config of its protocol. Ten
of the eleven hold a `run` method.

Warning: `io.valkyrja.application.entry.Grpc` holds no `run` method. It holds
`bootstrap(config)`, which returns the application, and `handle(config, call)`,
which dispatches one call.

```java
public final class App {

    public static void main(String[] args) throws IOException {
        ExchangeHttp.run(new HttpConfig());
    }
}
```

The CLI entry takes the arguments of the process as well.

```java
Cli.run(new CliConfig(), args);
```

### The optional adapters

The JDK `HttpServer` needs no dependency, so `ExchangeHttp` is the default. Each
other adapter needs the SDK of its runtime, and the build declares that SDK as
`compileOnly`.

Warning: a `compileOnly` dependency is absent from the published POM, so the SDK
does not reach the classpath of a consumer. An application that runs `JettyHttp`
declares `org.eclipse.jetty:jetty-server` in its own build.

The framework compiles and runs with none of the SDKs present. A consumer pulls
the one runtime that it uses, and no other.

## Configuration

`io.valkyrja.application.data.contract.ConfigContract` holds the settings of
every application.

| Property        | Holds                                                        |
| :-------------- | :----------------------------------------------------------- |
| `namespace`     | The root package of the application                          |
| `dir`           | The base directory                                           |
| `version`       | The version of the application                               |
| `environment`   | The name of the environment                                  |
| `debugMode`     | Whether the application runs in debug mode                   |
| `timezone`      | The default time zone, which the kernel sets at construction |
| `key`           | The application key                                          |
| `dataPath`      | The directory of the generated data classes                  |
| `dataNamespace` | The package of the generated data classes                    |
| `providers`     | The component providers of the application                   |
| `callbacks`     | A callback that runs against the application at boot         |

Three contracts extend it, one for each protocol.

`HttpConfigContract` adds `port`, and one list for each of the seven HTTP
middleware stages. `CliConfigContract` adds `applicationName`,
`defaultCommandName`, and one list for each of the six CLI middleware stages.
`GrpcConfigContract` adds `port`, `maxInboundMessages`, and one list for each of
the seven gRPC middleware stages.

Two more contracts tell a CLI command how to boot another protocol.
`CliHttpConfigContract` holds `httpConfig`, and `CliGrpcConfigContract` holds
`grpcConfig`. Neither extends `ConfigContract`, so a CLI config record
implements each one beside `CliConfigContract`. Neither has a default record,
because no default config of another protocol is usable. The `http:list`
command reads `CliHttpConfigContract`, and the
[cli component](../cli/README.md) describes the command.

```java
public record AppCliConfig(...) implements CliConfigContract, CliHttpConfigContract {}
```

Each contract has a record that implements it: `Config`, `HttpConfig`,
`CliConfig`, and `GrpcConfig`. The no-argument constructor of each record holds
the defaults.

| Config       | Port    | Component provider                 |
| :----------- | :------ | :--------------------------------- |
| `Config`     | —       | `ApplicationComponentProvider`     |
| `HttpConfig` | `8080`  | `HttpApplicationComponentProvider` |
| `CliConfig`  | —       | `CliApplicationComponentProvider`  |
| `GrpcConfig` | `50051` | `GrpcApplicationComponentProvider` |

`HttpConfig` also holds `LogThrowableCaughtMiddleware` in its
`throwableCaughtMiddleware` list. Every other middleware list is empty.

`GrpcConfig` reads `maxInboundMessages` as
`GrpcConfigContract.DEFAULT_MAX_INBOUND_MESSAGES`, which is `1000`, when the
argument is `null`.

Each record is immutable. The compact constructor copies each list, so a later
write to the source list does not reach the config.

### A config of the application

Write a record that implements the contract of the protocol, and list the
component providers of the application.

```java
public record AppHttpConfig(...) implements HttpConfigContract {}
```

The container publishes the config under `ConfigContract`, under each contract
it implements, and under the class of the record itself. `App.bootstrapServices`
binds them all. Resolve the config through a contract, so a service still works
when the application swaps the record.

```java
HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
```

## The bootstrap sequence

The protocol entry calls `App.start(config, factory)`, which runs six steps.
`Http.start(config)`, `Cli.start(config)`, and `Grpc.start(config)` pass the
factory of their protocol.

1. `defaultExceptionHandler()` runs when `debugMode` is `true`.
2. `appStart()` records the start value from `Microtime.get()`. The
   [support component](../support/README.md) describes the time source.
3. `directory(config.dir())` sets the base path of `Directory`.
4. `getContainer()` builds a `Container`.
5. The factory builds the application of the protocol: `HttpValkyrja`,
   `CliValkyrja`, or `GrpcValkyrja`. The constructor sets the default time zone
   from `config.timezone()`.
6. `bootstrapServices(app, container, config)` binds the application and the
   config, runs each config callback, and loads the container data.

`bootstrapServices` binds the container under `ContainerContract`. It binds the
application under `ApplicationContract`, and under
`HttpApplicationContract`, `CliApplicationContract`, or
`GrpcApplicationContract` when the application implements it. It binds the
config under `ConfigContract`, and under each config contract that the config
implements, `CliHttpConfigContract` and `CliGrpcConfigContract` included. It
also binds the config under the class of the record itself.

`App.app(config, factory)` runs steps 4 to 6 alone. `Http.app(config)` boots an
Http application in a new container that way, and it leaves the process-wide
state of steps 1 to 3 as it is.

Warning: the time zone in step 5 is process-wide. An application that
`Http.app` boots sets the default time zone from its own config.

`loadContainerData` publishes `ContainerDataContract` when no binding holds it,
and it merges the result into the container.
`io.valkyrja.container.provider.ServiceProvider.publishData` performs the
publication. It reads every service provider of the application, and it
registers each one. The [container component](../container/README.md) describes
the registration.

Warning: an application that publishes `ContainerDataContract` before this step
ships a generated data class, and the framework then registers no provider at
all. The guard reads `isSingleton`, so publish the key with `bindSingleton` or
with `setSingleton`. A key that `bind` registered leaves the guard `false`, and
the framework ignores the generated class in silence.

Each method of `App` is `public static`, so a runtime that cannot extend the
class still reproduces the sequence.

## The provider hierarchy

`io.valkyrja.application.provider.contract.ComponentProviderContract` declares
three methods. Each one returns the providers of one kind.

```java
List<ComponentProviderContract> getComponentProviders(ApplicationContract app);

List<ServiceProviderContract> getContainerProviders(ApplicationContract app);

List<ListenerProviderContract> getEventProviders(ApplicationContract app);
```

A component provider returns the component providers it depends on from
`getComponentProviders`, and its own providers from the other two methods.

Each protocol has a contract that extends `ComponentProviderContract` and adds
the method for the routes of that protocol:

| Contract                        | Adds               |
| :------------------------------ | :----------------- |
| `HttpComponentProviderContract` | `getHttpProviders` |
| `CliComponentProviderContract`  | `getCliProviders`  |
| `GrpcComponentProviderContract` | `getGrpcProviders` |

A component implements only the contract of each protocol that it returns routes
for. A component that returns no route implements `ComponentProviderContract`
alone.

```java
public class AppComponentProvider implements HttpComponentProviderContract {

    @Override
    public List<HttpRouteProviderContract> getHttpProviders(ApplicationContract app) {
        return List.of(new AppHttpRouteProvider());
    }
}
```

Warning: the application of a protocol reads routes only from a provider that
implements the contract of that protocol. A `getHttpProviders` method on a
provider that does not implement `HttpComponentProviderContract` is never
called.

### Loading order

`Valkyrja.getProviders` reads `config.providers()`, and it walks each one. The
walk is depth first, and it adds a nested provider before the provider that
holds it.

Warning: the container holds one publisher for each key, and the provider that
registers last owns the key. List the component provider of the application so
that the walk reaches it last. A provider whose `getComponentProviders` returns
the framework providers meets that rule, because the walk adds the framework
providers first.

```java
public class AppComponentProvider implements ComponentProviderContract {

    @Override
    public List<ComponentProviderContract> getComponentProviders(ApplicationContract app) {
        return List.of(new HttpApplicationComponentProvider());
    }

    @Override
    public List<ServiceProviderContract> getContainerProviders(ApplicationContract app) {
        return List.of(new AppServiceProvider());
    }
}
```

The kernel caches each list after the first call, so the walk runs once.

### The component providers of the framework

| Provider                           | Loads                                                                     |
| :--------------------------------- | :------------------------------------------------------------------------ |
| `ApplicationComponentProvider`     | The container and the event components                                    |
| `HttpApplicationComponentProvider` | The application component, the four HTTP components, and the log component |
| `CliApplicationComponentProvider`  | The application component, the four CLI components, and the log component |
| `GrpcApplicationComponentProvider` | The application component, and the three gRPC components                  |

The framework ships no provider for a combination of protocols. A CLI command
that reads another protocol boots that protocol's application, and the
[cli component](../cli/README.md) describes the `http:list` command.

## Accessing the application

`io.valkyrja.application.kernel.contract.ApplicationContract` holds the
container, the three provider lists, and three settings: `getDebugMode`,
`getEnvironment`, and `getVersion`. `App.bootstrapServices` binds the kernel, so
any service resolves it.

```java
ApplicationContract app = container.getSingleton(ApplicationContract.class);
```

Each protocol has an application contract that extends `ApplicationContract`
and adds the route reader of that protocol.

| Contract                  | Adds               | Implemented by |
| :------------------------ | :----------------- | :------------- |
| `HttpApplicationContract` | `getHttpProviders` | `HttpValkyrja` |
| `CliApplicationContract`  | `getCliProviders`  | `CliValkyrja`  |
| `GrpcApplicationContract` | `getGrpcProviders` | `GrpcValkyrja` |

Each implementation extends `io.valkyrja.application.kernel.abstract_.Valkyrja`,
which holds the provider walk, the callbacks, and the config readers. The route
reader collects from each component provider that implements the component
provider contract of its protocol.

The routing service provider of each protocol resolves the application contract
of that protocol. Resolve the shared contract in a service that needs only the
container, the environment, or the debug mode.

```java
HttpApplicationContract app = container.getSingleton(HttpApplicationContract.class);
```

## Persistent workers

A worker runtime boots once, and it serves many requests.
`io.valkyrja.application.entry.abstract_.WorkerHttp` and
`io.valkyrja.application.entry.abstract_.WorkerGrpc` hold that lifecycle.

`bootstrap(config)` starts the application, and it returns the kernel. After that
call a request writes nothing directly into the container of the kernel. A lookup
that container answers for a child still changes the container, and the
[container component](../container/README.md) states what the lookup changes.

`dispatch(app, data, request, emitter)` handles one request. It builds a
`ChildContainer` from the frozen parent and the snapshot, wraps the kernel in an
`HttpChildApplication`, resolves the request handler from the child, and hands
the response to the emitter. `WorkerGrpc` wraps the kernel in a
`GrpcChildApplication` the same way. The child binds itself under
`ApplicationContract` and under the application contract of its protocol. The [container component](../container/README.md)
describes the child.

```java
HttpApplicationContract app = ExchangeHttp.bootstrap(config);
ContainerData data = (ContainerData) app.getContainer().getData();

// For each request:
ExchangeHttp.dispatch(app, data, request, emitter);
```

Capture the snapshot once, after the bootstrap. Each request reads that one
snapshot, and each child copies from it.

`bootstrapParentServices(app)` and `bootstrapThrowableHandler(app, container)`
are both empty. The first is the seam for resolving an expensive shared service
at startup, so the first request does not pay for it. The second is the seam for
registering an error handler. The [throwable component](../throwable/README.md)
describes the handler contract.

Warning: neither method can be overridden. Both are `public static`, and Java
hides a static method in a subclass instead of overriding it, so `bootstrap`
still calls the empty base method. A subclass that declares either name
compiles, runs, and does nothing.

Every method that an entry class calls is `public static` for that reason: an
application reproduces the sequence in its own entry class rather than extending
one. Call the steps in order, and call your own method where a seam sits.

```java
public final class AppHttp {

    public static HttpApplicationContract bootstrap(HttpConfigContract config) {
        HttpApplicationContract app = Http.start(config);

        registerThrowableHandler(app);
        warmTheRouteCollection(app);

        return app;
    }

    private static void registerThrowableHandler(ApplicationContract app) {
        // Bind the throwable handler of the application here.
    }

    private static void warmTheRouteCollection(ApplicationContract app) {
        app.getContainer().getSingleton(RouteCollectionContract.class);
    }
}
```

## Directories

`io.valkyrja.application.directory.Directory` builds a path from the base path.
`App.start` sets the base path from `config.dir()`.

| Method                            | Returns                                 |
| :-------------------------------- | :-------------------------------------- |
| `basePath(path)`                  | `<base>/<path>`                         |
| `appPath(path)`                   | `<base>/app/<path>`                     |
| `dataPath(path)`                  | `<base>/data/<path>`                    |
| `publicPath(path)`                | `<base>/public/<path>`                  |
| `resourcesPath(path)`             | `<base>/resources/<path>`               |
| `srcPath(path)`                   | `<base>/src/<path>`                     |
| `storagePath(path)`               | `<base>/storage/<path>`                 |
| `frameworkStoragePath(path)`      | `<base>/storage/framework/<path>`       |
| `frameworkStorageCachePath(path)` | `<base>/storage/framework/cache/<path>` |
| `logsStoragePath(path)`           | `<base>/storage/logs/<path>`            |

Each method takes a nullable path. Pass `null` for the directory itself.

```java
String logs = Directory.logsStoragePath(null);
```

## Framework information

`io.valkyrja.application.constant.ApplicationInfo` holds three constants:
`VERSION`, `VERSION_BUILD_DATE_TIME`, and `ASCII`. The release automation writes
the first two.

## Exceptions

The component ships `ApplicationRuntimeException` and
`ApplicationInvalidArgumentException`. Both are abstract, and both implement
`ApplicationThrowable`. The component throws neither one today. The
[throwable component](../throwable/README.md) describes the hierarchy.
