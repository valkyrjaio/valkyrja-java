# The HTTP Application

## Introduction

`io.valkyrja.http.application` boots an HTTP application. It builds on the
[application component](../../application/README.md), which holds what the application of
every protocol shares: the base config, the bootstrap sequence, and the provider
hierarchy.

## Entry points

An entry class is grouped by its runtime.

| Class                           | Runtime              | Boots        |
| :------------------------------ | :------------------- | :----------- |
| `entry.App`                     | CGI, or a servlet    | Each request |
| `entry.exchange.ExchangeApp`    | The JDK `HttpServer` | Once         |
| `entry.exchange.ExchangeCgiApp` | The JDK `HttpServer` | Each request |
| `entry.jetty.JettyApp`          | Jetty                | Once         |
| `entry.netty.NettyApp`          | Netty                | Once         |
| `entry.tomcat.TomcatApp`        | Tomcat               | Once         |

```java
public final class Orders {

    public static void main(String[] args) throws IOException {
        new ExchangeApp().run(new HttpConfig());
    }
}
```

The JDK `HttpServer` needs no dependency, so `ExchangeApp` is the default. The
[application component](../../application/README.md) describes the dependency of each
other runtime.

`entry.abstract_.App` holds the boot steps that every HTTP entry class shares, and
`entry.abstract_.WorkerApp` is the base for a persistent runtime.

## Configuration

`data.contract.HttpConfigContract` extends `ConfigContract`. It adds `port`, and one list
for each HTTP middleware stage.

`data.HttpConfig` is the record that implements it. The no-argument constructor sets the
port `8080`, and it lists `HttpApplicationComponentProvider` and
`LogThrowableCaughtMiddleware`. Every other middleware list is empty.

The boot binds the config under `HttpConfigContract` too:

```java
HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
```

## The application

`kernel.Valkyrja` implements `kernel.contract.ApplicationContract`. The boot binds it
under the shared contract and under this one, and a worker does the same for the
`kernel.ChildApplication` of each request.

A component provider with HTTP routes implements
`provider.contract.ComponentProviderContract`, which extends the shared contract.

Warning: an HTTP application reads the routes of these providers only. It ignores the
`getHttpProviders` of a provider that implements the shared contract alone, and it reports
no error.

`provider.HttpApplicationComponentProvider` loads the application component, the HTTP
message, middleware, routing and server components, and the log component. It registers no
command.

## Persistent workers

A persistent entry class boots once, and it serves each request in a child container. The
[application component](../../application/README.md) describes that lifecycle.

`WorkerApp.handle(app, data, request, emitter)` takes a supplier that reads the
request, and it hands the request to `dispatch()`. A request with an invalid
method, protocol version or `Host` throws a `HttpInvalidArgumentException` from
the supplier. A supplier that calls `RequestFactory.jsonFromGlobals()` also
throws one for an invalid JSON body. `handle()` then hands the response of
`getInvalidRequestResponse()` to the emitter, which is a 400. No middleware runs
for that request. Each worker HTTP entry calls `handle()`. `NettyApp` gives the
same 400 before that call for a request that Netty cannot decode.

```java
ExchangeApp entry = new ExchangeApp();
ApplicationContract app = entry.bootstrap(config);
ContainerData data = (ContainerData) app.getContainer().getData();

// For each request:
entry.handle(app, data, () -> entry.getRequest(exchange), emitter);
```

An emitter of your own writes each header line with `sendHeaders()`. It
gives each cookie a line of its own, because a browser does not split a
`Set-Cookie` line:

```java
entry.sendHeaders(response, nativeResponse::addHeader);
```

It takes the body from `getBodyBytes()`. A middleware can read the body of a
response, and `getBodyBytes()` still gives all of it:

```java
nativeResponse.getOutputStream().write(entry.getBodyBytes(response));
```
