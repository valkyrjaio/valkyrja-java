# The HTTP Application

## Introduction

`io.valkyrja.http.application` boots an HTTP application. It builds on the
[application component](../../application/README.md), which holds what the application of
every protocol shares: the base config, the bootstrap sequence, and the provider
hierarchy.

## Entry points

An entry class is grouped by its runtime. A worker entry boots once, and it serves each
request in a child container. `CgiApp` is not a worker entry: it boots, serves one request,
and returns.

| Class                    | Runtime              |
| :----------------------- | :------------------- |
| `entry.App`              | The JDK `HttpServer` |
| `entry.cgi.CgiApp`       | One request          |
| `entry.jetty.JettyApp`   | Jetty                |
| `entry.netty.NettyApp`   | Netty                |
| `entry.tomcat.TomcatApp` | Tomcat               |

```java
public final class Orders {

    public static void main(String[] args) throws IOException {
        new App().run(new HttpConfig());
    }
}
```

The JDK `HttpServer` needs no dependency, so `entry.App` is the default. The
[application component](../../application/README.md) describes the dependency of each
other runtime.

`entry.abstract_.App` holds the steps that every HTTP entry class shares. They boot the
application, serve one request, and read a response for the runtime.
`entry.abstract_.WorkerApp` extends it for a persistent runtime.

## Configuration

`data.contract.HttpConfigContract` extends `ConfigContract`. It adds `port`, one list for
each HTTP middleware stage, and `requestBodyLimit`
([The limit of a request body](#the-limit-of-a-request-body)).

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

## One request in one process

`entry.cgi.CgiApp` serves the request that a web server gives to a process with the Common
Gateway Interface (CGI):

| Step                       | Does                                                        |
| :------------------------- | :---------------------------------------------------------- |
| `getServerParams()`        | Reads the environment of the process                        |
| `getContentLength(server)` | Gets the length of the body from `CONTENT_LENGTH`           |
| `readInput(length)`        | Reads that many bytes from the standard input               |
| `readBody(length, limit)`  | Reads the body, and refuses one above the limit             |
| `getRequest(limit)`        | Builds the request                                          |
| `emit(response)`           | Sends the head and the body                                 |
| `getHead(response)`        | Gets the `Status` line, the other headers and an empty line |
| `write(bytes)`             | Writes to the standard output                               |

```java
public final class OrdersCgi extends CgiApp {
    public static void main(String[] args) {
        new OrdersCgi().run(new HttpConfig());
    }
}
```

The path comes from `REQUEST_URI`. Configure the web server to set it, because CGI itself
does not define that variable.

A request with an invalid method, protocol version, `Host` or content length gets the response of
`getInvalidRequestResponse()`, which is a 400. No middleware runs for that request.

The body has `CONTENT_LENGTH` bytes, so a request without that variable has an empty body. A
body above `requestBodyLimit` of the config gets the response of `getTooLargeRequestResponse()`, which is
a 413. Where the client breaks off, `run()` throws `HttpRequestIncompleteBodyException`, and
the process ends with no response.

Warning: write nothing else to the standard output. The web server reads it as the response.

## Persistent workers

A persistent entry class boots once, and it serves each request in a child container. The
[application component](../../application/README.md) describes that lifecycle.

`WorkerApp.handle(app, data, request, emitter)` takes a supplier that reads the
request, and it hands the request to `dispatch()`. A request with an invalid
method, protocol version or `Host` throws a `HttpInvalidArgumentException` from
the supplier. So does a `multipart/form-data` body that cannot be parsed, such as one
with no boundary in the media type. A supplier that calls
`RequestFactory.jsonFromGlobals()` also throws one for an invalid JSON body. `handle()` then hands the response of
`getInvalidRequestResponse()` to the emitter, which is a 400. No middleware runs
for that request. Each worker HTTP entry calls `handle()`. `NettyApp` gives the
same 400 before that call for a request that Netty cannot decode.

```java
App entry = new App();
ApplicationContract app = entry.bootstrap(config);
ContainerData data = (ContainerData) app.getContainer().getData();

// For each request:
entry.handle(app, data, () -> entry.getRequest(exchange, config.requestBodyLimit()), emitter);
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

### The limit of a request body

Each worker HTTP entry reads a request body into memory, and it keeps no more than
`requestBodyLimit` of the config, which is 8 MiB by default. It answers 413 to a larger
body, with a `Content-Length` or without one, and it sends no answer where the client
breaks off. No middleware runs for such a request.

The entry reads the rest of a larger body to its end and discards it, because a client that
is still sending can miss the answer on a closed connection. A client can send without an
end, so limit the size of a request body in the proxy in front of the server too.

`handle()` throws `HttpRequestIncompleteBodyException` where the client breaks off. In an
entry of your own, catch it and close the connection.

Set the limit in your config:

```java
public record AppHttpConfig(..., Integer requestBodyLimit) implements HttpConfigContract {}

new App().run(new AppHttpConfig(..., 32 * 1024 * 1024));
```

Warning: each request in progress can hold a body as large as the limit, and its form and
its files take more memory. Send a very large file to a file store rather than raise the
limit for every route.
