# Upgrade Guide

What to change in an application when it moves to the next major version. The
newest version comes first.

## From 26 to 27

### Before You Start

Upgrade the application to the latest version 26 release first. This guide starts
from that release.

### Application

#### The application key has no default

This change affects an application that reads `key()` of `Config`, `HttpConfig`, `CliConfig`
or `GrpcConfig`, and that builds the config with the no-argument constructor. `key()` is now
an empty string. In version 26 it is `secret_app_key`.

The default was a published key, because every installation of the framework carried the
same one. No component of the framework reads the key.

An application from the version 26 starter app passes `some_secret_app_key` itself, which is a
published key too. Replace it.

1. Build the config with the constructor that takes each value, and pass a secret of your
   own as `key`. Read it from the secret store of the deployment:

   ```java
   // Before
   new Config();

   // After
   String key = System.getenv("APP_KEY");

   if (key == null || key.isEmpty()) {
       throw new IllegalStateException("APP_KEY is not set.");
   }

   new Config(
           "App",
           System.getProperty("user.dir"),
           "1.0.0",
           "production",
           false,
           "UTC",
           key,
           "app/provider/data",
           "app.provider.data",
           List.of(new ApplicationComponentProvider()),
           List.of());
   ```

2. Encrypt or sign again each value that you protected with the published key.

Warning: the framework does not check the key. Code that encrypts or signs with an empty key
can run without an error, so make your application fail when the key is empty.

#### The shared `App` and `Valkyrja` classes change

This change affects a class of yours that extends
`io.valkyrja.application.entry.abstract_.App`. The class has a type parameter for the
application that it builds, and `getApplication()` is abstract:

```java
// Before
public class OrdersEntry extends App {}

// After
public class OrdersEntry extends App<ApplicationContract> {

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new OrdersApplication(container, config);
    }
}

public class OrdersApplication extends io.valkyrja.application.kernel.abstract_.Valkyrja {

    public OrdersApplication(ContainerContract container, ConfigContract config) {
        super(container, config);
    }
}
```

An entry class that serves HTTP extends `io.valkyrja.http.application.entry.abstract_.App`
instead, or `WorkerApp` of the same package for a server. Each one builds the HTTP
application, and it binds the HTTP config. An entry class that runs commands extends
`io.valkyrja.cli.application.entry.App`, and one that serves gRPC extends
`io.valkyrja.grpc.application.entry.abstract_.App`. Each does the same for its protocol.

#### The entry points are instances

This change affects every application. Each method of the entry classes is now an
instance method, except `App.getAppStart()`. A static method has no override, so version
26 ran the method of the framework and ignored yours without an error.

1. Construct the entry point, and call the method on it:

   ```java
   // Before
   ExchangeHttp.run(new HttpConfig());

   // After
   new io.valkyrja.http.application.entry.App().run(new HttpConfig());
   ```

   A class of yours that extends an entry class constructs itself in `main()`, which
   stays static:

   ```java
   // Before
   public static void main(String[] args) throws IOException {
       run(new HttpConfig());
   }

   // After
   public static void main(String[] args) throws IOException {
       new OrdersHttp().run(new HttpConfig());
   }
   ```

   The classes of `entry.abstract_` are abstract. Where your code calls a step on one of
   them, extend the class, or construct a concrete entry such as
   `io.valkyrja.http.application.entry.App`.

2. In a class of yours that extends an entry class, find each method that has the name of
   a method of the framework. Make it public, remove `static`, and add `@Override`:

   ```java
   // Before
   public class OrdersHttp extends ExchangeHttp {

       public static void bootstrapThrowableHandler(
               ApplicationContract app, ContainerContract container) {}
   }

   // After
   public class OrdersHttp extends io.valkyrja.http.application.entry.App {

       @Override
       public void bootstrapThrowableHandler(
               ApplicationContract app, ContainerContract container) {}
   }
   ```

   Warning: the framework now runs such a method. Read the body of each one first.

3. Give `GrpcBridge.registry()` and `GrpcBridge.handler()` the entry point as the first
   argument. The bridge dispatches each call through it:

   ```java
   // Before
   HandlerRegistry registry = GrpcBridge.registry(app, data);

   // After
   HandlerRegistry registry = GrpcBridge.registry(entry, app, data);
   ```

#### Only `start()` sets the default time zone

This change affects code that calls `App.app()`, or that constructs `Valkyrja`, without
`App.start()`. It also affects a kernel class of your own that overrides
`bootstrapTimezone()`, and an application with a `timezone` that Java does not know. The
constructor of `Valkyrja` no longer sets the default time zone of the JVM.

1. Set the time zone in code that does not call `start()`:

   ```java
   // Before
   ApplicationContract app = Http.app(config);

   // After
   CgiApp entry = new CgiApp();
   entry.bootstrapTimezone(config.timezone());

   ApplicationContract app = entry.app(config);
   ```

2. Remove an override of `bootstrapTimezone()` from your kernel class. The method is now
   public on `io.valkyrja.application.entry.abstract_.App`, and it takes the id. Override
   it in your entry class.
3. Correct a `timezone` that does not exist. `start()` now throws
   `ApplicationInvalidTimezoneIdException` for it. In version 26 the application ran in the
   zone `GMT` without an error.
   The ids of Java are case-sensitive, so write `UTC` and not `utc`.

#### The shared application classes are abstract

This change affects code that names `io.valkyrja.application.kernel.Valkyrja` or
`io.valkyrja.application.kernel.ChildApplication`, which version 27 removes. Use the class of
your protocol:

| Protocol | Application                                    | Child application                                      |
| :------- | :--------------------------------------------- | :----------------------------------------------------- |
| HTTP     | `io.valkyrja.http.application.kernel.Valkyrja` | `io.valkyrja.http.application.kernel.ChildApplication` |
| CLI      | `io.valkyrja.cli.application.kernel.Valkyrja`  | None                                                   |
| gRPC     | `io.valkyrja.grpc.application.kernel.Valkyrja` | `io.valkyrja.grpc.application.kernel.ChildApplication` |

A class of your own that serves no protocol extends
`io.valkyrja.application.kernel.abstract_.Valkyrja`.

### Http

#### The HTTP application classes move to `io.valkyrja.http.application`

This change affects every application that serves HTTP. Replace each name. A name in the
table starts at `io.valkyrja.`:

| Version 26                                              | Version 27                                                   |
| :------------------------------------------------------ | :----------------------------------------------------------- |
| `application.data.contract.HttpConfigContract`          | `http.application.data.contract.HttpConfigContract`          |
| `application.data.HttpConfig`                           | `http.application.data.HttpConfig`                           |
| `application.entry.Http`                                | `http.application.entry.cgi.CgiApp`                          |
| `application.entry.abstract_.WorkerHttp`                | `http.application.entry.abstract_.WorkerApp`                 |
| `application.entry.exchange.ExchangeHttp`               | `http.application.entry.App`                                 |
| `application.entry.jetty.JettyHttp`                     | `http.application.entry.jetty.JettyApp`                      |
| `application.entry.netty.NettyHttp`                     | `http.application.entry.netty.NettyApp`                      |
| `application.entry.tomcat.TomcatHttp`                   | `http.application.entry.tomcat.TomcatApp`                    |
| `application.provider.HttpApplicationComponentProvider` | `http.application.provider.HttpApplicationComponentProvider` |

Generate the cache again, because the generated data can name an old class.

#### A component provider with HTTP routes implements the HTTP contract

This change affects an application with a component provider that returns a route provider
from `getHttpProviders()`. An HTTP application reads that method only on a provider that
implements `io.valkyrja.http.application.provider.contract.ComponentProviderContract`.

Warning: the application gets no error for a provider that does not implement it. The
routes are absent, and each one answers 404.

The contract extends the shared one, so the class changes one name:

```java
// Before
public class AppComponentProvider
        implements io.valkyrja.application.provider.contract.ComponentProviderContract {}

// After
public class AppComponentProvider
        implements io.valkyrja.http.application.provider.contract.ComponentProviderContract {}
```

#### `ExchangeCgiHttp` is gone

This change affects an application that uses or extends
`io.valkyrja.application.entry.exchange.ExchangeCgiHttp`. The class started the server of
the JDK, and it never read or answered a request of that server.

- For the server of the JDK, use `io.valkyrja.http.application.entry.App`. It boots once, and
  it serves each request in a child container.
- For a process that serves one request, use `io.valkyrja.http.application.entry.cgi.CgiApp`.

```java
// Before
ExchangeCgiHttp.run(new HttpConfig());

// After
new io.valkyrja.http.application.entry.App().run(new HttpConfig());
```

`run()` of `App` declares `IOException`, so a caller declares or catches it.

Warning: a service that holds the state of one request must not be in the parent container of
`App`, because every request shares the parent.

#### `CgiApp` reads the request of the process

This change affects an application that extends or runs the entry class for one request. The
class built an empty request, and it started the response with an HTTP status line. It now
reads the environment and the standard input of the process, and it writes a response that
starts with a `Status` header.

- Remove your own `getRequest()`, and give the limit in a call. `CgiApp` holds
  `getRequest(int requestBodyLimit)` only, which reads the environment and the standard input,
  and keeps no more than `requestBodyLimit`.
- Configure the web server to set `REQUEST_URI`. Without it, each request has the path `/`.
- Move an override of `run()` or `send()` in a request handler, or of `send()` in a response,
  into an override of `emit()` in the entry class. The entry calls `handle()` and
  `terminate()` of the handler only, and it writes the response itself.

```java
// Before, in a class that extends the entry
public static ServerRequestContract getRequest() {
    return RequestFactory.fromGlobals(System.getenv(), readInput());
}

// After: no method, because CgiApp reads both
```

Warning: a `getRequest()` that stays in your class gives no error, and the entry does not
call it.

#### Only an HTTP entry class binds `HttpConfigContract`

This change affects an application that starts through another entry class, with a config
that implements `HttpConfigContract`. The HTTP middleware handlers and the router resolve
the contract, so each one throws `ContainerInvalidReferenceException` without the binding.
Bind the contract in your entry class:

```java
public class OrdersCli extends io.valkyrja.cli.application.entry.App {

    @Override
    public void bindConfig(ConfigContract config, ContainerContract container) {
        super.bindConfig(config, container);

        if (config instanceof HttpConfigContract httpConfig) {
            container.setSingleton(HttpConfigContract.class, httpConfig);
        }
    }
}
```

#### The HTTP entry classes build the HTTP application

This change affects an entry class of yours that overrides or calls one of these methods.
The HTTP contract is `io.valkyrja.http.application.kernel.contract.ApplicationContract`:

| Method                                                                          | Change                                                                                 |
| :------------------------------------------------------------------------------ | :------------------------------------------------------------------------------------- |
| `getApplication()`, `start()`, `app()` and `bootstrap()`                        | It returns the HTTP contract                                                           |
| `getChildApplication()`                                                         | It takes and returns the HTTP contract                                                 |
| `bootstrapParentServices()`, `getChildContainer()`, `dispatch()` and `handle()` | It takes the HTTP contract                                                             |
| `bootstrapChildContainer()`                                                     | It takes the HTTP contract, and it binds the application under both contracts          |
| `bootstrapServices()`                                                           | It takes the HTTP contract, and `bindConfig()` and `bindApplication()` do the bindings |

`bootstrapThrowableHandler()` still takes the shared `ApplicationContract`. A class that
overrides it and one of the methods above writes one of the two contracts with its package.

#### `HttpApplicationComponentProvider` registers no CLI provider

This change affects a CLI application that lists `HttpApplicationComponentProvider` and
uses a service of `HttpRoutingCliComponentProvider`. Remove the HTTP provider from the CLI
application, and boot the HTTP application in the command that reads it. Pass the HTTP
config of your application, because it names your routes:

```java
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.routing.collection.contract.RouteCollectionContract;

ApplicationContract httpApp =
        new io.valkyrja.http.application.entry.App().app(new AppHttpConfig());

RouteCollectionContract routes =
        httpApp.getContainer().getSingleton(RouteCollectionContract.class);
```

#### The UUID and VLID route patterns reject a value that no version generates

This change affects an application with a route parameter that uses the `UUID` pattern or a
`VLID` pattern of `io.valkyrja.http.routing.constant.Regex`. Such a route no longer matches
these values, and the request gets a 404 when no other route matches the path:

- For `UUID`, a UUID with a version digit outside `1` to `8`. The nil UUID and the max UUID
  are two of them.
- For `UUID`, a UUID with a fourth group that does not start with `8`, `9`, `a` or `b`.
- For each `VLID` pattern, a value with the letter `I`, `L`, `O` or `U`, or with a first
  character outside `0` to `7`.
- For each `VLID` pattern, a value without the version digit at the fourteenth character,
  or with a length that does not belong to that version. Version 1 has 26 characters,
  version 2 has 30, version 3 has 22, and version 4 has 18. In version 26, each pattern
  accepts 26 characters only, so `VLID_V2`, `VLID_V3` and `VLID_V4` match no value that
  they matched before.

The pattern of one UUID version, such as `UUID_V4`, rejects these UUIDs in version 26
already, so such a route loses no match.

Each UUID, ULID and VLID pattern now accepts both letter cases. Version 26 accepts only
lowercase in a UUID, and only uppercase in a ULID or a VLID. Where your code compares such
an id as text, convert it to one case first.

Where a route must match one of these values, give the parameter a pattern of your own:

```java
// Before
new Parameter("id", Regex.UUID);

// After
new Parameter("id", "[0-9A-Fa-f]{8}(?:-[0-9A-Fa-f]{4}){3}-[0-9A-Fa-f]{12}");
```

For a value that a `VLID` pattern of version 26 accepts, use `[0-9A-Za-z]{26}`.

#### The route stages of the middleware move to `io.valkyrja.http.routing.middleware`

This change affects an application that has middleware for `RouteMatched`,
`RouteNotMatched` or `RouteDispatched`, or that names a handler of one of these
stages. It also affects an application that calls one of their publishers.

1. Replace each name:

   | Version 26                                                                    | Version 27                                                                            |
   | :---------------------------------------------------------------------------- | :------------------------------------------------------------------------------------ |
   | `io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract`         | `io.valkyrja.http.routing.middleware.contract.RouteMatchedMiddlewareContract`         |
   | `io.valkyrja.http.middleware.handler.contract.RouteMatchedHandlerContract`    | `io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract`    |
   | `io.valkyrja.http.middleware.handler.RouteMatchedHandler`                     | `io.valkyrja.http.routing.middleware.handler.RouteMatchedHandler`                     |
   | `io.valkyrja.http.middleware.contract.RouteNotMatchedMiddlewareContract`      | `io.valkyrja.http.routing.middleware.contract.RouteNotMatchedMiddlewareContract`      |
   | `io.valkyrja.http.middleware.handler.contract.RouteNotMatchedHandlerContract` | `io.valkyrja.http.routing.middleware.handler.contract.RouteNotMatchedHandlerContract` |
   | `io.valkyrja.http.middleware.handler.RouteNotMatchedHandler`                  | `io.valkyrja.http.routing.middleware.handler.RouteNotMatchedHandler`                  |
   | `io.valkyrja.http.middleware.contract.RouteDispatchedMiddlewareContract`      | `io.valkyrja.http.routing.middleware.contract.RouteDispatchedMiddlewareContract`      |
   | `io.valkyrja.http.middleware.handler.contract.RouteDispatchedHandlerContract` | `io.valkyrja.http.routing.middleware.handler.contract.RouteDispatchedHandlerContract` |
   | `io.valkyrja.http.middleware.handler.RouteDispatchedHandler`                  | `io.valkyrja.http.routing.middleware.handler.RouteDispatchedHandler`                  |
   | `io.valkyrja.http.middleware.data.RouteMatchedResult`                         | `io.valkyrja.http.routing.middleware.data.RouteMatchedResult`                         |

   ```java
   // Before
   import io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract;
   import io.valkyrja.http.middleware.data.RouteMatchedResult;

   // After
   import io.valkyrja.http.routing.middleware.contract.RouteMatchedMiddlewareContract;
   import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
   ```

2. Replace a call to `publishRouteMatchedHandler`, `publishRouteNotMatchedHandler` or
   `publishRouteDispatchedHandler` of `HttpMiddlewareServiceProvider` with the method of
   the same name of `HttpRoutingServiceProvider`. `HttpMiddlewareServiceProvider` no
   longer has these methods.
3. Move an entry of `publishers()` that binds your own handler for one of these stages from
   a subclass of `HttpMiddlewareServiceProvider` to a subclass of
   `HttpRoutingServiceProvider`.

   Warning: an entry that stays in the old subclass gives no error. The application then
   uses the framework's own handler, because `HttpRoutingServiceProvider` binds it later.

4. Generate the cache again. The generated container data names the handler contracts
   and the provider that publishes them.

#### The response cache replays a response, and it stores less

This change affects an application that lists
`io.valkyrja.http.server.middleware.CacheResponseMiddleware`, and an application that extends
it. It also affects an application that uses
`io.valkyrja.http.server.generator.ResponseFileGenerator` or its contract
`io.valkyrja.http.server.generator.contract.ResponseFileGeneratorContract`, which no longer exist.

Version 26 stored responses and never served one. Version 27 answers a later request from the
cache, so no middleware after `CacheResponseMiddleware` and no middleware of the route runs for
it. One entry answers every visitor.

1. Delete every file in the directory of the response cache, because the key and the format of
   an entry have changed.
2. List `CacheResponseMiddleware` after each `RequestReceived` middleware that refuses a request,
   or that changes the host, the scheme, the path or the query.
3. Keep a route out of the cache where a middleware of the route checks the visitor by another
   sign than a cookie or an `Authorization` header. Override `isCacheableRequest()` for it.
4. Move each override of these methods, which no longer exist:

   | Version 26                                       | Version 27                                                                                    |
   | :----------------------------------------------- | :-------------------------------------------------------------------------------------------- |
   | `shouldNotCache()`                               | `isCacheableRequest()` or `isCacheableResponse()`, which return `true` for what may be stored |
   | `getHashedPath()` and `getCachePathForRequest()` | `getCacheKey()`, which returns the text that the middleware hashes                            |

   ```java
   // Before
   @Override
   protected boolean shouldNotCache(ServerRequestContract request, ResponseContract response) {
       return request.getUri().getPath().equals("/account")
               || super.shouldNotCache(request, response);
   }

   // After
   @Override
   protected boolean isCacheableRequest(ServerRequestContract request) {
       return !request.getUri().getPath().equals("/account")
               && super.isCacheableRequest(request);
   }
   ```

   Warning: an override of a removed method never runs, so a page that it kept out of the cache
   goes to every visitor. The compiler reports it only when the method has the `@Override`
   annotation.

5. Override `isCacheableRequest()` where every visitor has a cookie. The cache does not use a
   request with a cookie or with an `Authorization` header, and it uses only `GET` and `HEAD`.
6. Override `getCacheKey()` where a response depends on an attribute, on a header or on the body
   of the request. Override `isCacheableResponse()` too where the response has a `Vary` header,
   because the cache stores no such response.
7. Expect a 4xx, a 206, a 304, and a response with `Set-Cookie`, or with `no-store`, `no-cache`
   or `private` in `Cache-Control`, from the handler each time. Expect the same for a body that is
   not valid UTF-8, such as an image or a compressed page. Expect an `Age` header in a replayed
   response.
8. Extend `io.valkyrja.support.generator.abstract_.FileGenerator` in an application that used
   `ResponseFileGenerator` to write a response to a file, and return the text of the file from
   `generateFileContents()`. Replace `ResponseFileGeneratorContract` with
   `io.valkyrja.support.generator.contract.FileGeneratorContract`.

#### The 413, 418, 422 and 510 status codes have their current names

This change affects an application that uses one of these constants of
`io.valkyrja.http.message.enum_.StatusCode` or `io.valkyrja.http.message.enum_.StatusText`.
It also affects an application, a client or a test that compares the reason phrase.

| Code | Version 26               | Version 27              | Source of the current name |
| :--- | :----------------------- | :---------------------- | :------------------------- |
| 413  | `PAYLOAD_TOO_LARGE`      | `CONTENT_TOO_LARGE`     | RFC 9110, section 15.5.14  |
| 418  | `I_AM_A_TEAPOT`          | `IM_A_TEAPOT`           | RFC 2324, section 2.3.2    |
| 422  | `UNPROCESSABLE_ENTITY`   | `UNPROCESSABLE_CONTENT` | RFC 9110, section 15.5.21  |
| 510  | `NOT_EXTENDED_OBSOLETED` | `NOT_EXTENDED`          | RFC 2774, section 7        |

The reason phrases of 413, 418 and 422 change too:

| Code | Version 26             | Version 27              |
| :--- | :--------------------- | :---------------------- |
| 413  | `Payload Too Large`    | `Content Too Large`     |
| 418  | `I Am A Teapot`        | `I'm a teapot`          |
| 422  | `Unprocessable Entity` | `Unprocessable Content` |

The version 26 names of 413 and 422 come from RFC 7231, section 6.5.11, and from
RFC 4918, section 11.2. RFC 9110 gives these codes the current names. RFC 9110 lists 418
as unused, so its name is the phrase of RFC 2324. In the IANA registry, "OBSOLETED" is a
remark on 510 and not a part of its name. The numbers do not change.

1. Replace each name.
2. Replace a phrase that your code compares. Compare the number instead where you can.

```java
// Before
Response.create(body, StatusCode.UNPROCESSABLE_ENTITY, null);

// After
Response.create(body, StatusCode.UNPROCESSABLE_CONTENT, null);
```

#### `RouteCollectionContract` keys `getAll()` by the route name

`getAll()` of `io.valkyrja.http.routing.collection.contract.RouteCollectionContract`
returns a map of routes. The key was the route path in version 26, and it is the
route name in version 27. `getAll(RequestMethod.ANY)` now also returns each route when
several routes share one path.

This change affects an application that calls `getAll()` and reads the keys of the map,
or that implements this contract.

1. Read the path from the route instead of the key:

   ```java
   Map<String, RouteContract> routes = collection.getAll(RequestMethod.ANY);

   // Before
   routes.forEach((path, route) -> print(path));

   // After
   routes.forEach((name, route) -> print(route.getPath()));
   ```

2. Use `getByPath()` to get a route by its path:

   ```java
   // Before
   RouteContract route = collection.getAll(RequestMethod.GET).get("/users");

   // After
   RouteContract route = collection.getByPath("/users", RequestMethod.GET);
   ```

   Warning: `getByPath()` throws `HttpRoutingInvalidRoutePathException` for a path that no
   route holds, where the map returned `null`. Call `hasPath()` first when the path can be
   absent.

3. Return the route name as the key from `getAll()` of your own implementation.

#### The host of a full uri target replaces the `Host` header

This change affects an application that reads the host of a request, when a client sends a
whole uri as the request target, such as `GET http://shop.example/cart`. Version 26 took the
host of the uri from the `Host` header there.

1. Expect the host of the target from `getUri()` and from the `Host` header. The server params
   keep the header that the server received.

2. Expect the path `/` and the host `example.com` for the target `http://example.com?next=/admin`.
   Version 26 gave the path `/admin`. The default entry `App` answers 404 to a target with no
   path.

#### The request factory rejects a request that is not valid

`RequestFactory` throws for a request method, a protocol version and a `Host`
header that is not valid. Each exception is a `HttpInvalidArgumentException`,
which extends `IllegalArgumentException`.

This change affects an application that calls `RequestMethod.from()`,
`ProtocolVersion.from()` or `RequestFactory`, or that has its own server entry.

| Input                                | Version 26                          | Version 27                                   |
| :----------------------------------- | :---------------------------------- | :------------------------------------------- |
| `RequestMethod.from("post")`         | Gives `POST`                        | `HttpRequestInvalidMethodException`          |
| `RequestMethod.from("PROPFIND")`     | `IllegalArgumentException`          | `HttpRequestInvalidMethodException`          |
| `ProtocolVersion.from("9")`          | `IllegalArgumentException`          | `HttpMessageInvalidProtocolVersionException` |
| A request with the method `ANY`      | Finds a route of each method        | `HttpRequestInvalidMethodException`          |
| The `Host` header `user@example.com` | Gives the host `user%40example.com` | `HttpUriInvalidFromStringException`          |

1. Give a request method in upper case, because a request method is case-sensitive:

   ```java
   RequestMethod method = RequestMethod.from(value.toUpperCase(Locale.ROOT));
   ```

2. Answer 400 in your own server entry when the factory throws:

   ```java
   try {
       request = RequestFactory.fromGlobals(server, body);
   } catch (HttpInvalidArgumentException e) {
       // Answer 400 here
   }
   ```

   In a worker entry, call `handle()` in place of `dispatch()`.
   It answers 400 for you, so the entry needs no `catch`:

   ```java
   entry.handle(app, data, () -> RequestFactory.fromGlobals(server, body), emitter);
   ```

#### `JsonServerRequest` parses only `application/json`, and reports a body that it cannot read

This change affects an application that builds a `JsonServerRequest`, for example with
`RequestFactory.jsonFromGlobals()`. Version 26 gives an empty parsed JSON collection for each
body in this table:

| Body                                       | Version 27                                   |
| :----------------------------------------- | :------------------------------------------- |
| Not valid JSON                             | Throws `HttpRequestInvalidJsonBodyException` |
| `null`, a number, a string, or a boolean   | Throws `HttpRequestInvalidJsonBodyException` |
| An array                                   | A collection with the positions as its names |
| An object that holds an object or an array | A collection that holds a nested collection  |
| An object with an integer above a `long`   | A collection that holds a `double`           |

Version 26 ignored text after a valid JSON value. Version 27 throws for such a body, and
for a body that nests more than 512 levels.

Version 26 looked for the text `application/json` in the `Content-Type` header. Version 27
compares the media type, in any case. It now parses a body of `Application/JSON`, and it
leaves the parsed JSON empty for another media type that holds the text, such as
`application/json-patch+json`. Where your application reads such a body, parse the body
yourself, and pass the result to `withParsedJson()`.

Where your application creates the request, catch the exception and answer with the status
code 400:

```java
// Before
ServerRequestContract request = RequestFactory.jsonFromGlobals(server, body);

// After
try {
    ServerRequestContract request = RequestFactory.jsonFromGlobals(server, body);
    // Dispatch the request
} catch (HttpRequestInvalidJsonBodyException exception) {
    // Answer with the status code 400
}
```

A `with` method no longer parses the body again. A copy now keeps the attributes, and it
keeps the parsed JSON that `withParsedJson()` set. Where your application sets a new JSON
body with `withBody()`, also call `withParsedJson()`.

#### A stream throws for an operation that its state or its mode does not allow

This change affects an application that does one of these:

- It uses a `Stream` after `close()` or `detach()`.
- It gives a `Stream` a `Mode`.
- It calls `detach()` of a `StreamContract`.
- It gives `read()` or `seek()` a negative value.
- It writes after a seek past the end.

| Call                                                     | Version 26             | Version 27                            |
| :------------------------------------------------------- | :--------------------- | :------------------------------------ |
| `read()` or `getContents()` of a closed stream           | Gives an empty string  | `HttpStreamUnreadableStreamException` |
| `read()` or `getContents()` of a write-only stream       | Gives the content      | `HttpStreamUnreadableStreamException` |
| `write()` of a closed or a read-only stream              | Writes                 | `HttpStreamUnwritableStreamException` |
| `seek()` or `rewind()` of a closed stream                | Moves the position     | `HttpStreamUnseekableStreamException` |
| `withBody()` of a message with a closed stream           | Takes the stream       | `HttpStreamUnseekableStreamException` |
| `tell()` of a closed stream                              | Gives the position     | `HttpStreamStreamTellException`       |
| `read()` with a negative length                          | Depends on the content | `HttpStreamInvalidLengthException`    |
| `seek()` to a negative position                          | Moves to the start     | `HttpStreamStreamSeekException`       |
| `write()` after a seek past the end                      | Writes at the old end  | Fills the gap with zero bytes         |
| `write()` with `Mode.WRITE_END` or `Mode.WRITE_READ_END` | Writes at the position | Writes at the end                     |
| `getMetadata()` of a closed stream                       | Gives the metadata     | Gives an empty map                    |
| `detach()` of a closed or a detached stream              | Gives a handle         | Gives `null`                          |

1. Ask `isReadable()`, `isWritable()` or `isSeekable()` before a call on a stream that
   other code can close.
2. Check the result of `detach()` for `null`.

```java
// Before
stream.detach().close();

// After
Closeable handle = stream.detach();

if (handle != null) {
    handle.close();
}
```

#### `StreamContract` reads and writes bytes

This change affects an application with its own implementation of
`io.valkyrja.http.message.stream.contract.StreamContract`. It also affects an application that sends
content that is not text, or that has an entry point of its own.

The contract declares `getBytes()` and `writeBytes()`. A `String` holds characters and not bytes,
so the methods of version 26 damage content that is not text, such as an image.

1. Add both methods to the class. `getBytes()` returns a copy of the bytes from the position to the end,
   and moves the position to the end. `writeBytes()` writes where `write()` writes, moves the position
   to the end of the written bytes, and returns their number.
   `getBytes()` throws where `getContents()` throws, and `writeBytes()` throws where `write()`
   throws:

   ```java
   // After
   @Override
   public byte[] getBytes() { /* ... */ }

   @Override
   public int writeBytes(byte[] bytes) { /* ... */ }
   ```

2. Where your code writes content that is not text to a response, such as an image, call `writeBytes()`.
   `write()` still damages such content:

   ```java
   // Before
   body.write(new String(image, StandardCharsets.UTF_8));

   // After
   body.writeBytes(image);
   ```

3. Where your own entry point sends a response, send the bytes of the body:

   ```java
   // Before
   output.write(response.getBody().getContents().getBytes(StandardCharsets.UTF_8));

   // After
   output.write(entry.getBodyBytes(response));
   ```

#### `UploadedFileContract` adds `getError()`

This change affects a class that implements `UploadedFileContract` and does not extend
`UploadedFile`. The contract now has the method `getError()`, so the class does not compile
until it has the method too.

Add the method. Return `UploadError.OK` for a file that has its contents:

```java
// Before
public class StoredFile implements UploadedFileContract {
}

// After
public class StoredFile implements UploadedFileContract {
    @Override
    public UploadError getError() {
        return UploadError.OK;
    }
}
```

#### A request body is bytes

This change affects an application that reads an uploaded file or a request body that is not text.
It also affects an application that calls or overrides one of these methods:

- `fromGlobals()` and `jsonFromGlobals()` of
  `io.valkyrja.http.message.request.factory.RequestFactory`, with a body
- `parse()`, `parseMultipart()` and `addPart()` of
  `io.valkyrja.http.message.request.factory.RequestBodyFactory`
- `request()` of `io.valkyrja.http.application.entry.abstract_.WorkerApp`
- `readBody()` of `App`, `JettyApp` and `TomcatApp`

Each method takes or returns the body as a `byte[]`. Version 26 used a `String`, which damaged an
uploaded image.

1. Give the methods the bytes that the server received, and do not decode them first:

   ```java
   // Before
   String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);

   // After
   byte[] body = input.readAllBytes();

   ServerRequestContract request = RequestFactory.fromGlobals(server, body);
   ```

2. Read a file or a body that is not text with `getBytes()`. `getContents()` still damages it:

   ```java
   // Before
   String image = file.getStream().getContents();

   // After
   byte[] image = file.getStream().getBytes();
   ```

#### The query, the parsed body and the cookies hold a list of values for each name

This change affects an application that builds or reads one of these collections:
`QueryParamCollection`, `ParsedBodyParamCollection` and `CookieParamCollection`. They no longer
implement `ParamCollectionContract`. They implement the new `ListParamCollectionContract`.

1. Give the constructor, `with()` and `withAdded()` a list for each name. `withAdded()` appends to
   the list of a name, and version 26 replaced the value:

   ```java
   // Before
   new QueryParamCollection(Map.of("id", "42"));

   // After
   new QueryParamCollection(Map.of("id", List.of("42")));
   ```

2. Replace `fromArray()` of these collections with the constructor.

3. Read a list from `getAll()`, `getOnly()` and `getAllExcept()`. `get()` gives the first value:

   ```java
   // Before
   Object id = request.getQueryParams().getAll().get("id");

   // After
   List<String> ids = request.getQueryParams().getValues("id");
   String id = request.getQueryParams().get("id");
   ```

4. Handle `null` from `get()` for a missing name. Version 26 gave an empty string.

5. Catch `HttpMessageInvalidParamException` for a list that is empty or that holds `null`.

6. Expect the first value of a repeated name from `get()`. For `?id=42&id=43`,
   `get("id")` gives `"42"`, and version 26 gave `"43"`.

7. Read a list for each name from `parseUrlEncoded()` of `RequestBodyFactory`, from
   `parseCookieHeader()` of `CookieFactory`, and from `parsedBody()` of `ParsedRequestBody`. Give
   `addPart()` of `RequestBodyFactory` a map of lists.

8. Separate two cookies with `; ` where your code writes a `Cookie` header. `a=1;b=2` gave the
   cookie `b` in version 26, and now it gives none. A browser always writes the space.

#### A request body has a limit

This change affects an application that receives a request body above 8 MiB, that receives
`multipart/form-data` without its boundary, that has an entry of its own, that has its own
implementation of `io.valkyrja.application.data.contract.HttpConfigContract`, that calls the
constructor of `HttpConfig` with every argument, or that calls or overrides one of these methods:

- `getRequest()` of `ExchangeHttp`, `JettyHttp` and `TomcatHttp`
- `readBody()` of `ExchangeHttp`, `JettyHttp` and `TomcatHttp`

Version 26 read a body of any size into memory, and `NettyHttp` refused a body above 64 KiB. Each
entry now keeps no more than `requestBodyLimit` of the config, and answers a larger body with the
status code 413.

1. Add `requestBodyLimit` to your config. It is the last argument of `HttpConfig`:

   ```java
   // Before
   public record AppHttpConfig(...) implements HttpConfigContract {}

   // After
   public record AppHttpConfig(..., Integer requestBodyLimit) implements HttpConfigContract {}
   ```

2. Give the limit to `getRequest()` and `readBody()`, and take it in an override:

   ```java
   // Before
   ServerRequestContract request = ExchangeHttp.getRequest(exchange);

   // After
   ServerRequestContract request =
           new io.valkyrja.http.application.entry.App()
                   .getRequest(exchange, config.requestBodyLimit());
   ```

3. In an entry of your own, keep no more than the limit. Read and discard the rest of a larger
   body, then throw `HttpRequestBodyTooLargeException`. Throw `HttpRequestIncompleteBodyException`
   where the client breaks off. `handle()` answers 413 to the first and throws the second on, so
   catch it and close the connection.

4. Where your own client sends `multipart/form-data`, send the boundary in the media type:

   ```http
   Content-Type: multipart/form-data; boundary=form-part
   ```

   An entry answers a multipart body that it cannot parse with the status code 400. Version 26
   ran the application with an empty form.

#### `ParamCollectionContract` requires `getValues()`

This change affects an application that has its own class for the server params, the
attributes, or the parsed JSON, and that does not extend `ParamCollection`. A class that
extends it inherits the method.

1. Add `getValues()`. Return a list of the one value, or an empty list for a name that the
   collection does not hold:

   ```java
   @Override
   public List<@Nullable Object> getValues(String key) {
       return has(key) ? Collections.singletonList(get(key)) : List.of();
   }
   ```

2. In a class for the parsed JSON, return the elements of the array for a name that holds a JSON
   array.

#### A request struct refuses a repeated name, unless the field declares a list

This change affects an application with a request struct for a query or a form, if a client
can repeat a name, such as `id=1&id=2` or `tags[]=a&tags[]=b`. Version 26 gave the last
value, and it dropped the others.

1. Override `getListFields()` in the struct, and return the name of each field that holds a
   list. Read such a field as a list, also for one value:

   ```java
   @Override
   protected List<String> getListFields() {
       return List.of("id", "tags[]");
   }
   ```

   In `getValidationRules()`, read the field with `getValues()`, and give rules for each value.
   The framework evaluates no rule until the struct overrides `validateAllRules()`.

2. Declare a field of a form with the literal name that the form sends, such as `tags[]`.

3. Otherwise, expect a 400 response for a repeated name. Override `validateOneValue()` in the
   struct where the application must accept the request. The field then takes the first value.

#### The uploaded files hold a list for each name

This change affects an application that builds or reads an `UploadedFileCollection`.

1. Give the constructor, `with()` and `withAdded()` a list for each name. `withAdded()` appends to
   the list of a name, and version 26 replaced the file:

   ```java
   // Before
   new UploadedFileCollection(Map.of("avatar", file));

   // After
   new UploadedFileCollection(Map.of("avatar", List.of(file)));
   ```

2. Replace `UploadedFileCollection.fromArray()` with the constructor, which rejects a value that is
   not valid with the same `UploadedFileInvalidParamException`.

3. Read a list from `getAll()`, `getOnly()` and `getAllExcept()`, and from `files()` of
   `ParsedRequestBody`. Give `addPart()` of `RequestBodyFactory` a map of lists for the files.

4. Read every file of a repeated name with the new `getValues()`. `get()` gives the first file of
   the name, and version 26 gave the last one.

5. Add `getValues()` to your own `UploadedFileCollectionContract`.

### Cli

#### The CLI application classes move to `io.valkyrja.cli.application`

This change affects every application that runs commands. Replace each name. A name in the
table starts at `io.valkyrja.`:

| Version 26                                             | Version 27                                                 |
| :----------------------------------------------------- | :--------------------------------------------------------- |
| `application.data.contract.CliConfigContract`          | `cli.application.data.contract.CliConfigContract`          |
| `application.data.CliConfig`                           | `cli.application.data.CliConfig`                           |
| `application.entry.Cli`                                | `cli.application.entry.App`                                |
| `application.provider.CliApplicationComponentProvider` | `cli.application.provider.CliApplicationComponentProvider` |

Generate the cache again, because the generated data can name an old class.

#### A component provider with commands implements the CLI contract

This change affects an application with a component provider that returns a route provider
from `getCliProviders()`. A CLI application reads that method only on a provider that
implements `io.valkyrja.cli.application.provider.contract.ComponentProviderContract`.

Warning: the application gets no error for a provider that does not implement it. The
commands are absent, and each one is unknown.

The contract extends the shared one, so the class changes one name:

```java
// Before
public class AppComponentProvider
        implements io.valkyrja.application.provider.contract.ComponentProviderContract {}

// After
public class AppComponentProvider
        implements io.valkyrja.cli.application.provider.contract.ComponentProviderContract {}
```

A provider with HTTP routes and commands implements the contract of each protocol.

#### The CLI entry class builds the CLI application

This change affects an entry class that overrides a method of `Cli`, or that extends the
shared `App` to run a command. Extend `io.valkyrja.cli.application.entry.App`. The CLI
contract is `io.valkyrja.cli.application.kernel.contract.ApplicationContract`:

- `getApplication()`, `start()` and `app()` return the CLI contract.
- `bootstrapServices()` takes the CLI contract.
- `bootstrapThrowableHandler()` still takes the shared `ApplicationContract`.

Warning: `run()` now calls `bootstrapThrowableHandler()`, which `Cli.run()` of version 26
did not call. An override in your entry class therefore starts to run.

Only this class binds `CliConfigContract` and the CLI contract of the application. The
routing of the CLI needs both, so an application that routes commands extends this class.

#### `CliConfig` lists no HTTP component

This change affects an application that keeps the default `providers` of `CliConfig`, and
whose commands resolve an HTTP service. The default is now
`CliApplicationComponentProvider`, which loads no HTTP component. Such a command boots the
HTTP application. See
[The CLI Application](src/main/java/io/valkyrja/cli/application/README.md#the-application).

#### The route stages of the middleware move to `io.valkyrja.cli.routing.middleware`

This change affects an application that has middleware for `RouteMatched`,
`RouteNotMatched` or `RouteDispatched`, or that names a handler of one of these
stages. It also affects an application that calls one of their publishers.

1. Replace each name:

   | Version 26                                                                   | Version 27                                                                           |
   | :--------------------------------------------------------------------------- | :----------------------------------------------------------------------------------- |
   | `io.valkyrja.cli.middleware.contract.RouteMatchedMiddlewareContract`         | `io.valkyrja.cli.routing.middleware.contract.RouteMatchedMiddlewareContract`         |
   | `io.valkyrja.cli.middleware.handler.contract.RouteMatchedHandlerContract`    | `io.valkyrja.cli.routing.middleware.handler.contract.RouteMatchedHandlerContract`    |
   | `io.valkyrja.cli.middleware.handler.RouteMatchedHandler`                     | `io.valkyrja.cli.routing.middleware.handler.RouteMatchedHandler`                     |
   | `io.valkyrja.cli.middleware.contract.RouteNotMatchedMiddlewareContract`      | `io.valkyrja.cli.routing.middleware.contract.RouteNotMatchedMiddlewareContract`      |
   | `io.valkyrja.cli.middleware.handler.contract.RouteNotMatchedHandlerContract` | `io.valkyrja.cli.routing.middleware.handler.contract.RouteNotMatchedHandlerContract` |
   | `io.valkyrja.cli.middleware.handler.RouteNotMatchedHandler`                  | `io.valkyrja.cli.routing.middleware.handler.RouteNotMatchedHandler`                  |
   | `io.valkyrja.cli.middleware.contract.RouteDispatchedMiddlewareContract`      | `io.valkyrja.cli.routing.middleware.contract.RouteDispatchedMiddlewareContract`      |
   | `io.valkyrja.cli.middleware.handler.contract.RouteDispatchedHandlerContract` | `io.valkyrja.cli.routing.middleware.handler.contract.RouteDispatchedHandlerContract` |
   | `io.valkyrja.cli.middleware.handler.RouteDispatchedHandler`                  | `io.valkyrja.cli.routing.middleware.handler.RouteDispatchedHandler`                  |

   ```java
   // Before
   import io.valkyrja.cli.middleware.contract.RouteMatchedMiddlewareContract;

   // After
   import io.valkyrja.cli.routing.middleware.contract.RouteMatchedMiddlewareContract;
   ```

2. Replace a call to `publishRouteMatchedHandler`, `publishRouteNotMatchedHandler` or
   `publishRouteDispatchedHandler` of `CliMiddlewareServiceProvider` with the method of
   the same name of `CliRoutingServiceProvider`. `CliMiddlewareServiceProvider` no
   longer has these methods.
3. Move an entry of `publishers()` that binds your own handler for one of these stages from
   a subclass of `CliMiddlewareServiceProvider` to a subclass of
   `CliRoutingServiceProvider`.

   Warning: an entry that stays in the old subclass gives no error. The application then
   uses the framework's own handler, because `CliRoutingServiceProvider` binds it later.

4. Generate the cache again. The generated container data names the handler contracts
   and the provider that publishes them.

#### The codes for a missing input and an unknown user have their `sysexits.h` values

This change affects a script that compares the exit status of a command, and code that writes
one of these two codes as a number. Every other code stays the same.

| Case       | Version 26 | Version 27 |
| :--------- | :--------- | :--------- |
| `NO_INPUT` | 67         | 66         |
| `NO_USER`  | 68         | 67         |

Warning: 67 means a missing input in version 26, and an unknown user in version 27. Change a
script and the application in the same release:

```bash
# Before
bin/app import users.csv
[[ $? -eq 67 ]] && echo 'The file does not exist.'

# After
bin/app import users.csv
[[ $? -eq 66 ]] && echo 'The file does not exist.'
```

#### An unknown command reports an error

This change affects an application with middleware for `RouteNotMatched`, and a script that
runs a command that does not exist. The output that the stage receives now has the exit code
`ERROR`, which is 1, and the message "Command `name` was not found." In version 26 it has the
exit code `SUCCESS` and no message.

Remove the message and the exit code that your middleware adds for the same purpose:

```java
// Before
return handler.routeNotMatched(
        input, output.withExitCode(ExitCode.ERROR).withAddedMessages(notFoundMessage));

// After
return handler.routeNotMatched(input, output);
```

Middleware that handles the command itself sets `ExitCode.SUCCESS` with `withExitCode()`, and
replaces the message with `withMessages()`.

#### A quiet output writes nothing when the exit code is the integer `0`

This change affects an application that gives `withExitCode()` the integer `0` on a quiet
output. The output now treats `0` as success, the same as `ExitCode.SUCCESS`, and writes no
message. In version 26 it writes the messages.

To write the messages of a successful run, turn off the quiet flag:

```java
// Before
output.withExitCode(0).withMessages(message).writeMessages();

// After
output.withIsQuiet(false).withExitCode(0).withMessages(message).writeMessages();
```

### Grpc

#### The gRPC application classes move to `io.valkyrja.grpc.application`

This change affects every application that serves gRPC. Replace each name. A name in the
table starts at `io.valkyrja.`:

| Version 26                                              | Version 27                                                   |
| :------------------------------------------------------ | :----------------------------------------------------------- |
| `application.data.contract.GrpcConfigContract`          | `grpc.application.data.contract.GrpcConfigContract`          |
| `application.data.GrpcConfig`                           | `grpc.application.data.GrpcConfig`                           |
| `application.entry.Grpc`                                | `grpc.application.entry.App`                                 |
| `application.entry.abstract_.WorkerGrpc`                | `grpc.application.entry.abstract_.WorkerApp`                 |
| `application.entry.grpc.GrpcBridge`                     | `grpc.application.entry.grpc.GrpcBridge`                     |
| `application.entry.jetty.JettyGrpc`                     | `grpc.application.entry.jetty.JettyApp`                      |
| `application.entry.netty.NettyGrpc`                     | `grpc.application.entry.netty.NettyApp`                      |
| `application.entry.tomcat.TomcatGrpc`                   | `grpc.application.entry.tomcat.TomcatApp`                    |
| `application.provider.GrpcApplicationComponentProvider` | `grpc.application.provider.GrpcApplicationComponentProvider` |

Generate the cache again, because the generated data can name an old class.

#### A component provider with gRPC routes implements the gRPC contract

This change affects an application with a component provider that returns a route provider
from `getGrpcProviders()`. A gRPC application reads that method only on a provider that
implements `io.valkyrja.grpc.application.provider.contract.ComponentProviderContract`.

Warning: the application gets no error for a provider that does not implement it. The
routes are absent, and each call to one gets `UNIMPLEMENTED`.

The contract extends the shared one, so the class changes one name:

```java
// Before
public class AppComponentProvider
        implements io.valkyrja.application.provider.contract.ComponentProviderContract {}

// After
public class AppComponentProvider
        implements io.valkyrja.grpc.application.provider.contract.ComponentProviderContract {}
```

A provider with routes of more than one protocol implements the contract of each protocol.

#### A gRPC entry class builds the gRPC application

This change affects an entry class that overrides a method of a gRPC entry, a server adapter
that calls one, and an entry class that extends the shared `App` to serve gRPC. Extend a class
of `io.valkyrja.grpc.application.entry`. The gRPC contract is
`io.valkyrja.grpc.application.kernel.contract.ApplicationContract`:

- `getApplication()`, `start()`, `app()`, `bootstrap()` and `getChildApplication()` return the
  gRPC contract.
- `bootstrapServices()`, `bindApplication()`, `bootstrapParentServices()`, `dispatch()`,
  `dispatchStreaming()`, `getChildContainer()`, `getChildApplication()` and
  `bootstrapChildContainer()` take it. So do `registry()` and `handler()` of `GrpcBridge`.
- `bootstrapChildContainer()` binds the application under both contracts.
- `bootstrapThrowableHandler()` still takes the shared `ApplicationContract`.

Only these classes bind `GrpcConfigContract` and the gRPC contract of the application. The
routing of gRPC needs both.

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

#### The route stages of the middleware move to `io.valkyrja.grpc.routing.middleware`

This change affects an application that has middleware for `RouteMatched`,
`RouteNotMatched` or `RouteDispatched`, or that names a handler of one of these
stages. It also affects an application that calls one of their publishers.

1. Replace each name:

   | Version 26                                                                    | Version 27                                                                            |
   | :---------------------------------------------------------------------------- | :------------------------------------------------------------------------------------ |
   | `io.valkyrja.grpc.middleware.contract.RouteMatchedMiddlewareContract`         | `io.valkyrja.grpc.routing.middleware.contract.RouteMatchedMiddlewareContract`         |
   | `io.valkyrja.grpc.middleware.handler.contract.RouteMatchedHandlerContract`    | `io.valkyrja.grpc.routing.middleware.handler.contract.RouteMatchedHandlerContract`    |
   | `io.valkyrja.grpc.middleware.handler.RouteMatchedHandler`                     | `io.valkyrja.grpc.routing.middleware.handler.RouteMatchedHandler`                     |
   | `io.valkyrja.grpc.middleware.contract.RouteNotMatchedMiddlewareContract`      | `io.valkyrja.grpc.routing.middleware.contract.RouteNotMatchedMiddlewareContract`      |
   | `io.valkyrja.grpc.middleware.handler.contract.RouteNotMatchedHandlerContract` | `io.valkyrja.grpc.routing.middleware.handler.contract.RouteNotMatchedHandlerContract` |
   | `io.valkyrja.grpc.middleware.handler.RouteNotMatchedHandler`                  | `io.valkyrja.grpc.routing.middleware.handler.RouteNotMatchedHandler`                  |
   | `io.valkyrja.grpc.middleware.contract.RouteDispatchedMiddlewareContract`      | `io.valkyrja.grpc.routing.middleware.contract.RouteDispatchedMiddlewareContract`      |
   | `io.valkyrja.grpc.middleware.handler.contract.RouteDispatchedHandlerContract` | `io.valkyrja.grpc.routing.middleware.handler.contract.RouteDispatchedHandlerContract` |
   | `io.valkyrja.grpc.middleware.handler.RouteDispatchedHandler`                  | `io.valkyrja.grpc.routing.middleware.handler.RouteDispatchedHandler`                  |
   | `io.valkyrja.grpc.middleware.data.RouteMatchedResult`                         | `io.valkyrja.grpc.routing.middleware.data.RouteMatchedResult`                         |

   ```java
   // Before
   import io.valkyrja.grpc.middleware.contract.RouteMatchedMiddlewareContract;
   import io.valkyrja.grpc.middleware.data.RouteMatchedResult;

   // After
   import io.valkyrja.grpc.routing.middleware.contract.RouteMatchedMiddlewareContract;
   import io.valkyrja.grpc.routing.middleware.data.RouteMatchedResult;
   ```

2. Replace a call to `publishRouteMatchedHandler`, `publishRouteNotMatchedHandler` or
   `publishRouteDispatchedHandler` of `GrpcMiddlewareServiceProvider` with the method of
   the same name of `GrpcRoutingServiceProvider`. `GrpcMiddlewareServiceProvider` no
   longer has these methods.
3. Move an entry of `publishers()` that binds your own handler for one of these stages from
   a subclass of `GrpcMiddlewareServiceProvider` to a subclass of
   `GrpcRoutingServiceProvider`.

   Warning: an entry that stays in the old subclass gives no error. The application then
   uses the framework's own handler, because `GrpcRoutingServiceProvider` binds it later.

4. Generate the cache again. The generated container data names the handler contracts
   and the provider that publishes them.

#### `ServiceCallContract` holds no route

This change affects an application that calls `getRoute()`, `hasRoute()` or `withRoute()`
on a call, that gives a route to the constructor of `ServiceCall`, or that has its own
implementation of `ServiceCallContract`.

A handler and the middleware of the route stages receive the route as an argument, and
the container holds it.

1. Use the route argument in a handler, and in `RouteMatched` and `RouteDispatched`
   middleware.
2. In other code, take the route from the container:

   ```java
   // Before
   RouteContract route = call.getRoute();

   // After
   RouteContract route =
           container.has(RouteContract.class)
                   ? container.getSingleton(RouteContract.class)
                   : null;
   ```

3. Remove the route argument from each `new ServiceCall(…)`, which comes after the
   messages.
4. To change the route, return another route from `RouteMatched` middleware.
5. Bind `ServiceCallContract` yourself before you call `dispatch()` on the router directly.
   Only the service handler binds the call.

### Event

#### `setListenersForEvent()` replaces the listeners of the event

This change affects an application that calls `setListenersForEvent()` or `setListenersForEventById()` for an
event that holds listeners already. Each method now removes the listeners of the event
before it registers the new ones. In version 26 it keeps them.

Call `addListener()` for each listener to keep the ones that are there:

```java
// Before
collection.setListenersForEventById(UserRegistered.class, listener);

// After
collection.addListener(listener.withEventId(UserRegistered.class));
```

Give a listener a name of its own for each event. When two events share a listener
by name and you replace the listeners of one event, the other event no longer runs the old
listener.

### Container

#### `ServiceProvider` is now `ContainerServiceProvider`

| Version 26                                       | Version 27                                                |
| :----------------------------------------------- | :-------------------------------------------------------- |
| `io.valkyrja.container.provider.ServiceProvider` | `io.valkyrja.container.provider.ContainerServiceProvider` |

This change affects an application that names, extends or calls this class, or whose
generated container data names it.

1. Rename the class in each import and each use:

   ```java
   // Before
   import io.valkyrja.container.provider.ServiceProvider;

   ServiceProvider.publishData(container);

   // After
   import io.valkyrja.container.provider.ContainerServiceProvider;

   ContainerServiceProvider.publishData(container);
   ```

2. Generate the cache again when your generated container data names the old class. The
   data of an application that publishes `ContainerDataContract` itself does not name it.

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
