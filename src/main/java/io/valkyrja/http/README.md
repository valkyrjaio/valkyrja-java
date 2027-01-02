# HTTP Routing & Middleware

## Introduction

The HTTP component turns a request into a response. It holds these sub-components.

| Sub-component | Holds                                                                                                  |
| :------------ | :----------------------------------------------------------------------------------------------------- |
| `message`     | The request, the response, the URI, the headers, the stream, and the uploaded files                    |
| `routing`     | The route, the collection, the collector, the processor, the matcher, the router, and the route stages |
| `middleware`  | The other middleware stages and their handlers                                                         |
| `server`      | The request handler and the middleware the framework ships                                             |
| `struct`      | The request struct and the response struct                                                             |
| `client`      | The contract of an HTTP client                                                                         |
| `application` | The HTTP application, its config, its component provider, and its entry classes                        |

The entry classes of the [HTTP application](application/README.md) start the component.

## The request handler

`io.valkyrja.http.server.handler.contract.RequestHandlerContract` runs one
request. `RequestHandler` is the default implementation, and `run` performs four
steps.

1. `handle(request)` binds the request as `ServerRequestContract`, runs the
   `RequestReceived` stage, and calls the router.
2. `sendingResponseHandler.sendingResponse(request, response)` runs the
   `SendingResponse` stage.
3. `send(response)` writes the status line, the headers, and the body.
4. `terminate(request, response)` runs the `ResponseSent` stage.

An entry class of the framework does not call `run` or `send`. It calls `handle`, runs the
`SendingResponse` stage, writes the response to its own runtime, and calls `terminate`.

A `RequestReceived` middleware can return another request for the router. Every
later stage then receives that request. When the middleware returns a response,
the later stages receive the request that arrived.

`handle` catches every `Throwable`.

Warning: the debug branch runs first, and it ends the request. When `debugMode`
is `true` the handler wraps the throwable in a `java.lang.RuntimeException` and
throws that out of `handle`. Nothing below this warning then happens: the
`ThrowableCaught` stage does not run, `run` never reaches `sendingResponse`,
`send`, or `terminate`, and no response reaches the client. A `catch` clause
that names the original type does not match the wrapper, so read the cause.
`HttpServerServiceProvider` reads `app.getDebugMode()` and passes it to the
constructor.

Warning: `HttpConfig` lists `LogThrowableCaughtMiddleware` by default, and debug
mode skips the stage that runs it. The one middleware the framework ships logs
nothing in the mode a developer runs.

Outside debug mode the handler builds a response from the throwable, and it runs
the `ThrowableCaught` stage with that response.

- A `HttpResponseException` that holds a response returns that response.
- A `HttpResponseException` that holds none returns a response with the status
  code of the exception.
- Every other throwable returns a 500 response.

A middleware of this stage can itself throw. The `RequestHandler` then sends the
error response that it built before the stage ran. It does not report the second
throwable, so catch and report a failure inside the middleware when you need a
record of it.

## The router

`io.valkyrja.http.routing.dispatcher.Router` matches the request, and it
dispatches the route.

1. The router decodes the path of the request URI, and it asks the matcher for a
   route.
2. A path that matches no route of that request method, and that matches a route
   of `RequestMethod.ANY`, returns a 405 response. The 405 response carries an
   `Allow` header that lists each request method the path matches. A path that
   matches nothing returns a 404 response. Each one runs the `RouteNotMatched`
   stage. The router adds no header to a response that a middleware returns, so
   set the `Allow` header on a response that replaces a 405.
3. The router appends the middleware of the route to five stage handlers, and it
   binds the route as `RouteContract`.
4. The router runs the `RouteMatched` stage. A middleware that returns a
   response stops the dispatch.
5. The router binds the route that the stage returned, and it calls the handler
   of that route.
6. The router runs the `RouteDispatched` stage with the response of the handler.

The handler is a
`BiFunction<ContainerContract, RouteContract, ResponseContract>`, so a handler
resolves its own dependencies from the container.

## The matcher

`io.valkyrja.http.routing.matcher.Matcher` trims the slashes of the path, and it
matches in two steps. It looks the path up in the static index first. It then
reads each regex of the request method, and it returns the first route whose
regex matches the whole path.

A dynamic route with a placeholder in its path matches through its regex only. A
request for the declared path itself, such as `/users/{id}`, returns a 404
response when the regex does not accept the text `{id}`.

A dynamic route reads its parameters from the named groups of the regex. A group
that the path does not fill takes the default of the parameter, and a parameter
with no default and no match keeps no value.

Java does not allow an underscore in the name of a group, so the processor writes
each underscore of a parameter name as `U5F`. The parameter `user_id` has the group
`userU5Fid`. Use that name when you write the regex of the route yourself.

Warning: a route cannot have two parameters whose groups get one name, such as `a_b` and
`aU5Fb`. The regex then does not compile, and the route matches no request.

`Matcher.castMatchValue` applies the cast that the parameter declares.
`withCast` sets that cast, and `@Parameter` declares no cast element, so a route
that needs one builds the parameter in code. The method asks `getService()` for
the type that `Cast.getType()` names, and it passes the matched text under the
key `CastArgument.VALUE`. The method returns the converted value when
`isConvert()` is `true`, and the type itself when `isConvert()` is `false`. The
matcher holds the container, so no data object reaches it. The
[type component](../type/README.md) describes `Cast`.

Warning: `getService()` reads only a service binding, and it skips the singleton
cache. An alias, and an instance that `setSingleton` holds, raise
`ContainerInvalidReferenceException`, which escapes `match()`. The container
builds a type that `bindSingleton` registers for each match, and not once for
the application. Register a cast type with `bind`.

## The processor

`io.valkyrja.http.routing.processor.Processor` builds the regex of a dynamic
route. It replaces each `{name}` placeholder with a named capture group, and it
wraps the result in `^` and `$`.

```java
// The path      /users/{id}
// The parameter @Parameter(name = "id", regex = Regex.NUM)
// The regex     ^\/users\/(?<id>\d+)$
```

Warning: the regex is a native Java pattern, and it carries no delimiter.
`java.util.regex.Pattern` takes no delimiter, and it reads a slash as a literal
character.

`io.valkyrja.http.routing.constant.Regex` holds the regex of each parameter
type, such as `NUM`, `SLUG`, `ALPHA`, `UUID`, and `ULID`.

Warning: the `regex` member of `@Parameter` defaults to an empty string, and the
processor then writes an empty capture group. Name a regex for every parameter.

An optional parameter takes the slash before it into the group, so
`/users/{id?}` matches `/users` as well.

## Defining a route

A route is a method of a controller class. `io.valkyrja.http.routing.attribute`
holds `@Route`, `@DynamicRoute`, and `@Parameter`.
`io.valkyrja.http.routing.attribute.route` holds `@Path`, `@Name`,
`@Middleware`, `@Handler`, `@RequestMethod`, `@RequestStruct`, and
`@ResponseStruct`.

```java
@Path("/api")
@Name("api")
public final class AppUserController {

    @Route(path = "/users", name = "index", requestMethods = {RequestMethod.GET})
    @Middleware(name = AppAuthMiddleware.class)
    public ResponseContract index(ContainerContract container, RouteContract route) {
        return new JsonResponse(
                Map.of("users", List.of()), StatusCode.OK, new HeaderCollection());
    }

    @DynamicRoute(
            path = "/users/{id}",
            name = "show",
            parameters = {@Parameter(name = "id", regex = Regex.NUM)})
    public ResponseContract show(ContainerContract container, RouteContract route) {
        DynamicRouteContract dynamic = (DynamicRouteContract) route;

        return new JsonResponse(
                Map.of("id", dynamic.getParameter("id").getValue()),
                StatusCode.OK,
                new HeaderCollection());
    }
}
```

| Annotation        | On                    | States                                                                   |
| :---------------- | :-------------------- | :----------------------------------------------------------------------- |
| `@Route`          | A method              | The path, the name, the request methods, the middleware, and the structs |
| `@DynamicRoute`   | A method              | The same, and the parameters of the path                                 |
| `@Parameter`      | A method, a parameter | One parameter of a dynamic route                                         |
| `@Path`           | A class, a method     | A prefix, and a suffix, for the path                                     |
| `@Name`           | A class, a method     | A prefix, and a suffix, for the name                                     |
| `@Middleware`     | A method              | One middleware class of the route                                        |
| `@Handler`        | A method              | The class and the method that run the route                              |
| `@RequestMethod`  | A method              | The request methods of the route                                         |
| `@RequestStruct`  | A method              | The request struct of the route                                          |
| `@ResponseStruct` | A method              | The response struct of the route                                         |

`@Route`, `@DynamicRoute`, `@Middleware`, and `@Parameter` are repeatable.

`io.valkyrja.http.routing.attribute.route.requestmethod` holds one annotation
for each method: `@Get`, `@Post`, `@Put`, `@Patch`, `@Delete`, `@Head`,
`@Options`, `@Connect`, `@Trace`, and `@Any`. Each one is a `@RequestMethod`
annotation with its own method set.

`io.valkyrja.http.routing.collector.AttributeRouteCollector` reads the
annotations of each declared method. It joins the `@Path` of the class, the
`path` of the route, and the `@Path` of the method, and it joins the three name
parts with a period. A `@Route` whose path holds a `{` placeholder becomes a
dynamic route.

The request methods of a `@Route` default to `HEAD` and `GET`.

## Route providers

`io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract` declares
two methods.

```java
List<Class<?>> getControllerClasses();

List<RouteContract> getRoutes();
```

`HttpRoutingServiceProvider.publishRouteCollection` reads every route provider
of the application. In debug mode it collects the routes from the annotations on
each boot. Otherwise it reads `HttpRoutingDataContract`, whose handlers are
direct method references, and no reflection runs.

Warning: `publishData` doubles as the publisher of `HttpRoutingDataContract`, so
an application that ships no generated routing data still resolves a full data
set. The [application component](../application/README.md) describes the
generated data.

## Middleware

The component holds these stages. `io.valkyrja.http.routing.middleware` holds
`RouteMatched`, `RouteNotMatched` and `RouteDispatched`, and
`io.valkyrja.http.middleware` holds the others.

| Stage             | Contract                            | Runs                                          |
| :---------------- | :---------------------------------- | :-------------------------------------------- |
| `RequestReceived` | `RequestReceivedMiddlewareContract` | Before the router reads the request           |
| `RouteMatched`    | `RouteMatchedMiddlewareContract`    | After the matcher matched a route             |
| `RouteNotMatched` | `RouteNotMatchedMiddlewareContract` | After the matcher matched no route            |
| `RouteDispatched` | `RouteDispatchedMiddlewareContract` | After the handler returned a response         |
| `ThrowableCaught` | `ThrowableCaughtMiddlewareContract` | After a throwable reached the request handler |
| `SendingResponse` | `SendingResponseMiddlewareContract` | Before the handler sends the response         |
| `ResponseSent`    | `ResponseSentMiddlewareContract`    | After the handler sent the response           |

`RequestReceived` returns a `RequestReceivedResult`, which holds a request and a
nullable response. `RouteMatched` returns a `RouteMatchedResult`, which holds a
route and a nullable response. A result that holds a response stops the
dispatch. Each other stage returns a response, and `ResponseSent` returns
nothing.

```java
public final class AppTimerMiddleware implements RouteDispatchedMiddlewareContract {

    @Override
    public ResponseContract routeDispatched(
            ServerRequestContract request,
            ResponseContract response,
            RouteContract route,
            RouteDispatchedHandlerContract handler) {
        return handler.routeDispatched(request, response, route);
    }
}
```

A middleware calls the handler to reach the next middleware of the stage. A
middleware that returns without the call stops the stage.

`HttpConfigContract` holds one list for each stage, and each list holds the
middleware of the whole application. A `@Middleware` annotation adds a
middleware to one route, and the router appends it when the route matches.

Warning: the handler appends each middleware, and it removes no duplicate. A
middleware that a config lists and an annotation names as well runs twice.

Warning: the handler resolves a middleware through `container.get`, so every
middleware class needs a binding. The
[container component](../container/README.md) describes the rule.

### The middleware the framework ships

| Class                             | Stage                             | Does                                                                              |
| :-------------------------------- | :-------------------------------- | :-------------------------------------------------------------------------------- |
| `LogThrowableCaughtMiddleware`    | `ThrowableCaught`                 | Logs the throwable through `LoggerContract`                                       |
| `RequestStructMiddleware`         | `RouteMatched`                    | Validates the request against the struct of the route                             |
| `ResponseStructMiddleware`        | `RouteDispatched`                 | Builds the body of the response from the response struct of the route             |
| `RedirectTrailingSlashMiddleware` | `RequestReceived`                 | Returns a redirect for a path that ends in a slash                                |
| `NoCacheResponseMiddleware`       | `SendingResponse`                 | Adds the `Expires`, `Cache-Control`, and `Pragma` headers that stop a cache       |
| `ViewRouteNotMatchedMiddleware`   | `RouteNotMatched`                 | Renders an error template into the body of the response                           |
| `CacheResponseMiddleware`         | `RequestReceived`, `ResponseSent` | Stores a response on disk, and replays it ([response caching](#response-caching)) |

`HttpConfig` lists `LogThrowableCaughtMiddleware` in its
`throwableCaughtMiddleware`, and it lists no other middleware. An application
that wants one of the others lists it in its own config.

`HttpServerServiceProvider` publishes a binding for four of the seven:
`LogThrowableCaughtMiddleware`, `RequestStructMiddleware`,
`ResponseStructMiddleware`, and `CacheResponseMiddleware`.

Warning: `RedirectTrailingSlashMiddleware`, `NoCacheResponseMiddleware`, and
`ViewRouteNotMatchedMiddleware` carry no binding. A config that lists one of the
three throws `ContainerInvalidReferenceException` on the first request, so the
application publishes a binding for it as well. `ViewRouteNotMatchedMiddleware`
takes the renderer as its one constructor argument, and the application supplies
it.

## Response caching

`CacheResponseMiddleware` stores a whole response on disk and replays it. It implements
two contracts, and a config lists it for both: the `RequestReceived` side reads the
cache, and the `ResponseSent` side writes it. `HttpServerServiceProvider` passes the
directory `response/` of the framework's storage cache, and the debug mode of the
application.

List `CacheResponseMiddleware` after each `RequestReceived` middleware that changes or
refuses a request. The cache reads the request that the earlier middleware returned,
and a replay answers at once. No later middleware of the stage runs then, and no stage
of the route runs. A check there refuses nobody.

### What the cache stores

One entry answers every visitor, so a response that belongs to one visitor must stay out
of the cache. Three protected methods decide, and an application can override each one:

| Method                  | Default                                                                                                                                                           |
| :---------------------- | :---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `getCacheKey()`         | The method, the scheme, the host with its port, the path, and the query                                                                                           |
| `isCacheableRequest()`  | `GET` or `HEAD`, with no `Authorization` header and with no cookie                                                                                                |
| `isCacheableResponse()` | A status below 400 that is not 206 or 304, with no `Set-Cookie` header, no `Vary` header, and no `no-store`, `no-cache` or `private` directive in `Cache-Control` |

The key holds no attribute, no request header and no body. A response that depends on one
goes to every visitor, such as a page in the language that a middleware put in an
attribute, or a `GET` route that answers from the body of the request. Add the value to
the key:

```java
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.server.middleware.CacheResponseMiddleware;

public class AppCacheResponseMiddleware extends CacheResponseMiddleware {

    public AppCacheResponseMiddleware(String filePath, boolean debug) {
        super(filePath, debug);
    }

    @Override
    protected String getCacheKey(ServerRequestContract request) {
        return super.getCacheKey(request) + "\n" + request.getAttributes().get("locale");
    }

    @Override
    protected boolean isCacheableRequest(ServerRequestContract request) {
        // A middleware of this route checks the visitor, and a replay skips it
        return !request.getUri().getPath().equals("/account")
                && super.isCacheableRequest(request);
    }
}
```

`HttpServerServiceProvider` covers only `CacheResponseMiddleware` itself. Publish a binding
for the subclass, and list the subclass for both stages in place of the parent.

The write side stores only the response to a request that the read side passed on. The read
side adds the key to the attributes of that request, as `valkyrja.http.responseCacheKey`.
The write side stores nothing when a later middleware changed a part of the key, or when a
`RequestReceived` middleware answered the request.

### How an entry lives

- Each entry is one JSON file with the status, the reason phrase, the headers and the body.
  A replay is a plain `Response`, and not the class of the response that was stored.
- A response is sent and not stored when its body is not valid UTF-8, such as an image or a
  compressed page, or when the body cannot be read again.
- An entry expires after 1800 seconds, which the protected field `ttl` holds. The next read
  deletes an expired entry, an entry that it cannot read, and an entry that
  `isCacheableResponse()` refuses.
- The middleware stores no response while an entry exists. It writes a new entry to a
  temporary file in the same directory and renames it, so no request reads a part of an
  entry.
- A replayed response has an `Age` header with the seconds since the middleware stored it. A
  request with a `Range` or an `If-None-Match` header gets the whole response.
- In debug mode the middleware still writes the cache, but it never reads it.
- A replay returns before route matching, so only the `SendingResponse` and `ResponseSent`
  stages still run.

Warning: the defaults know a visitor only by a cookie and by the `Authorization` header.
Override `isCacheableRequest()` in an application that uses another sign, such as an
`X-Api-Key` header or the address of the client. Otherwise the response to one visitor
goes to every other one.

Warning: the directory can grow without a limit. The middleware deletes an expired entry
only when a request with the same key arrives, and any visitor can send a new query each
time. Delete the files that are older than the lifetime on a schedule. Where a route
reads no query, also refuse a request that has one in `isCacheableRequest()`.

`NoCacheResponseMiddleware` keeps a response out of the browser's cache and out of this
cache, because its `Cache-Control` holds `no-store`.

## Structs

A struct states the shape of the data of one route.

`io.valkyrja.http.struct.request.contract.RequestStructContract` reads the
request. `values()` names the parameters that the struct takes, and
`getValidationRules` returns the rules of each one. `RequestStructMiddleware`
runs three checks for a route that holds a request struct.

- A request that carries a parameter the struct does not name returns a 413
  response.
- A query or a form that repeats a field of one value returns a 400 response.
- A request that fails the validation returns a 400 response.

`io.valkyrja.http.struct.response.contract.ResponseStructContract` builds the
data of the response. `asMap()` maps each key of the data to the key that the
response holds, and `getStructuredData(data, includeAll)` performs the mapping.

Three abstract request structs read one part of the request:
`QueryRequestStruct`, `ParsedBodyRequestStruct`, and `JsonRequestStruct`. The
[validation component](../validation/README.md) describes the rules, and the
[type component](../type/README.md) describes `ArrayableContract`.

### A field that holds a list

A field takes one value, and `getListFields()` names each field that holds a list. The
client cannot choose: `?tag=a` and `?tag=a&tag=b` both give a list for a list field.

```java
public class SearchRequestStruct extends QueryRequestStruct {

    @Override
    public Map<String, String> asMap() {
        return Map.of("term", "term", "id", "id", "tags[]", "tags[]");
    }

    @Override
    public List<String> values() {
        return List.of("term", "id", "tags[]");
    }

    @Override
    protected List<String> getListFields() {
        return List.of("id", "tags[]");
    }
}
```

```java
// ?term=a&id=42&id=43&tags[]=red
Map<String, Object> data = new SearchRequestStruct().getDataFromRequest(request);

// { "term": "a", "id": ["42", "43"], "tags[]": ["red"] }
```

A list field of a JSON request gives the elements of the array. The data leaves out a field
that the request does not hold. A bracket in a name is a literal character, so declare
`tags[]` with its brackets.

Warning: read a list field with `getValues` in `getValidationRules` too, and give rules for
each value. `get` gives only the first value of a name in a query or a form. The framework
evaluates no rule until the struct overrides `validateAllRules`, as the
[validation component](../validation/README.md) shows.

A query or a form that repeats any other field throws `HttpStructRepeatedFieldException`,
and the client gets a 400 response. Override `validateOneValue` to accept the request. The
field then takes the first value:

```java
@Override
protected void validateOneValue(String name, List<String> values) {}
```

`JsonRequestStruct` makes no such check, and a field of one value can then hold an array.
Check its type with a rule.

## The message sub-component

| Package    | Holds                                                                                                              |
| :--------- | :----------------------------------------------------------------------------------------------------------------- |
| `request`  | `Request`, `ServerRequest`, and the factory that reads a native request                                            |
| `response` | `Response`, `TextResponse`, `HtmlResponse`, `JsonResponse`, `XmlResponse`, `RedirectResponse`, and `EmptyResponse` |
| `uri`      | `Uri`, its factory, and the scheme and port types                                                                  |
| `header`   | `Header`, the collection, and the typed headers                                                                    |
| `stream`   | `Stream`, its factory, and the seek and mode enums                                                                 |
| `file`     | `UploadedFile`, its collection, and the `UploadError` enum                                                         |
| `param`    | The parameter collections, one for each part of a request                                                          |
| `enum_`    | `RequestMethod`, `StatusCode`, `StatusText`, `ProtocolVersion`, and `SameSite`                                     |

A `StatusCode` reports its class by the ranges of RFC 9110. `isRedirect()`
covers 3xx, `isClientError()` covers 4xx, `isServerError()` covers 5xx, and
`isError()` covers 4xx and 5xx together.

`MessageContract` holds the protocol version, the headers, and the body.
`RequestContract` adds the request target, the request method, and the URI.

A client can send a whole uri as the request target. The host of that uri then replaces the
`Host` header, because a server must ignore the header there:

```java
// GET http://shop.example/cart
// Host: other.example
request.getHeaders().getHeaderLine(HeaderName.HOST); // "shop.example"
request.getUri().getHost();                          // "shop.example"
```

The scheme is the one of the connection, and not the one of the target. `JettyApp` and
`TomcatApp` answer 400 to an HTTP/1.1 request when the target and the header name different
hosts. The default entry `App` answers 404 to a target with no path, such as `http://example.com`,
because the server of the JDK does not pass it on.

Warning: the server params keep what the server received. Read the host from the uri or from
the header, and not from `getServerParams()`.

`ServerRequestContract` adds six collections: the server params, the cookies,
the query, the uploaded files, the parsed body, and the attributes. Five of the
six live in the `param` package, and the uploaded file collection lives in the
`file` package. The `param` package also holds `ParsedJsonParamCollection`,
which `JsonServerRequestContract.getParsedJson` returns.

The query, the parsed body, and the cookies map each name to the list of its
values, because a name can repeat. A name is a literal string, so `filter[tag]`
is one name:

```java
// ?id=42&id=43&filter[tag]=a
QueryParamCollectionContract query = request.getQueryParams();

query.get("id"); // "42"
query.getValues("id"); // ["42", "43"]
query.get("filter[tag]"); // "a"
query.withAdded(Map.of("id", List.of("44"))).getValues("id"); // ["42", "43", "44"]
```

`get()` returns `null` for a missing name, and `getValues()` returns an empty
list.

An uploaded file reports its upload error with `getError()`, which is `UploadError.OK` for a file
that has its contents. `getStream()` and `moveTo()` throw `UploadedFileUploadErrorException` for
every other value. The server entry points build each file with `UploadError.OK`.
A browser also sends a part for an empty file input, so check `hasClientFilename()` too.

The uploaded files map each name to the list of its files, because a form can
send several files with one name:

```java
// <input type="file" name="docs[]" multiple>
UploadedFileCollectionContract files = request.getUploadedFiles();

files.get("docs[]"); // the first file
files.getValues("docs[]"); // every file, in order
```

`get()` throws `UploadedFileInvalidKeyException` for a name with no file, so call
`has()` first when a file is optional. A browser also sends a part for an empty
file input, so check `hasClientFilename()` of the file too.

`JsonServerRequest` parses a body with the media type `application/json`. `get` returns a
nested collection for an object and for an array. The names of an array are the
positions of its elements, so the first name is `"0"`.

```java
// {"user":{"name":"Ada"},"tags":["new"]}
ParsedJsonParamCollectionContract json = request.getParsedJson();

var user = (ParsedJsonParamCollectionContract) json.get("user");
var tags = (ParsedJsonParamCollectionContract) json.get("tags");

user.get("name"); // "Ada"
tags.get("0"); // "new"
json.getValues("tags"); // ["new"]
```

`getValues` gives the elements of a JSON array, and a list of the one value for every other
value. The server params and the attributes have it too.

Warning: the constructor throws `HttpRequestInvalidJsonBodyException` for a body
that is not valid JSON, for a body that is not an object or an array, such as
`null` or `5`, and for a body that nests more than 512 levels. An empty body gives an
empty collection.

Warning: only the constructor parses the body. `withBody` and `withHeaders` keep the
parsed JSON of the request. Call `withParsedJson` to replace it.

Each message is immutable. A `with` method returns a new message.

```java
ResponseContract response =
        new JsonResponse(Map.of("id", 1), StatusCode.OK, new HeaderCollection())
                .withStatusCode(StatusCode.CREATED);
```

Where `getContents` returns text that holds characters and not bytes, the contract also
has `getBytes` and `writeBytes`, which use the byte type of the language. Call them for a
body that is not text, such as an image:

```java
var body = new Stream();
body.writeBytes(image);
body.rewind();

byte[] bytes = body.getBytes();
```

Warning: in such a port, `getContents`, `read` and the string form of the stream
damage a body that is not text. `read` can also split a character, because it counts
bytes.

`io.valkyrja.http.message.response.factory.contract.ResponseFactoryContract`
declares five methods: `createResponse`, `createTextResponse`,
`createJsonResponse`, `createJsonpResponse`, and `createRedirectResponse`.

```java
ResponseContract response = responseFactory.createJsonResponse(
        Map.of("id", 1), StatusCode.CREATED, null);
```

Each method takes a nullable status code and a nullable header collection. The
factory uses an empty collection for a `null` collection, and `StatusCode.OK`
for a `null` status code.

Warning: `createRedirectResponse` uses `StatusCode.FOUND` instead, which is 302.
Name the status code to send a 301.

Warning: the factory holds no method for `HtmlResponse`, `XmlResponse`, and
`EmptyResponse`. Construct one of the three directly.

## The client

`io.valkyrja.http.client.manager.contract.ClientContract` declares one method.

```java
ResponseContract sendRequest(RequestContract request);
```

Warning: the port ships no implementation of the contract, and no provider binds
it. An application that sends a request implements the contract, and publishes
the implementation.

## Container bindings

| Binding key                      | Published by                    | Resolves to                                        |
| :------------------------------- | :------------------------------ | :------------------------------------------------- |
| `ResponseFactoryContract`        | `HttpMessageServiceProvider`    | `ResponseFactory`                                  |
| `RequestReceivedHandlerContract` | `HttpMiddlewareServiceProvider` | `RequestReceivedHandler`                           |
| `ThrowableCaughtHandlerContract` | `HttpMiddlewareServiceProvider` | `ThrowableCaughtHandler`                           |
| `SendingResponseHandlerContract` | `HttpMiddlewareServiceProvider` | `SendingResponseHandler`                           |
| `ResponseSentHandlerContract`    | `HttpMiddlewareServiceProvider` | `ResponseSentHandler`                              |
| `RouterContract`                 | `HttpRoutingServiceProvider`    | `Router`                                           |
| `RouteCollectionContract`        | `HttpRoutingServiceProvider`    | `RouteCollection`, filled from the route providers |
| `MatcherContract`                | `HttpRoutingServiceProvider`    | `Matcher`                                          |
| `UrlContract`                    | `HttpRoutingServiceProvider`    | `Url`                                              |
| `RouteCollectorContract`         | `HttpRoutingServiceProvider`    | `AttributeRouteCollector`                          |
| `ProcessorContract`              | `HttpRoutingServiceProvider`    | `Processor`                                        |
| `RoutingResponseFactoryContract` | `HttpRoutingServiceProvider`    | `RoutingResponseFactory`                           |
| `HttpRoutingDataContract`        | `HttpRoutingServiceProvider`    | The collected routing data                         |
| `RouteMatchedHandlerContract`    | `HttpRoutingServiceProvider`    | `RouteMatchedHandler`                              |
| `RouteNotMatchedHandlerContract` | `HttpRoutingServiceProvider`    | `RouteNotMatchedHandler`                           |
| `RouteDispatchedHandlerContract` | `HttpRoutingServiceProvider`    | `RouteDispatchedHandler`                           |
| `RequestHandlerContract`         | `HttpServerServiceProvider`     | `RequestHandler`                                   |
| `LogThrowableCaughtMiddleware`   | `HttpServerServiceProvider`     | The middleware instance                            |
| `RequestStructMiddleware`        | `HttpServerServiceProvider`     | The middleware instance                            |
| `ResponseStructMiddleware`       | `HttpServerServiceProvider`     | The middleware instance                            |
| `CacheResponseMiddleware`        | `HttpServerServiceProvider`     | The middleware instance                            |
| `ListCommand`                    | `HttpRoutingCliServiceProvider` | The command that lists the routes                  |

The framework ships one default for each key, and an application replaces a
default with a publisher of its own. The
[container component](../container/README.md) describes a service provider, and
the [application component](../application/README.md) describes the order in
which the providers register.

## Exceptions

Each sub-component except `application` holds its own throwables, and the
contracts nest two levels deep.

Six contracts extend `HttpThrowable`: `HttpMessageThrowable`,
`HttpRoutingThrowable`, `HttpMiddlewareThrowable`, `HttpServerThrowable`,
`HttpStructThrowable`, and `HttpClientThrowable`.

The message sub-component nests its own six under `HttpMessageThrowable`:
`HttpRequestThrowable`, `HttpResponseThrowable`, `HttpUriThrowable`,
`HttpHeaderThrowable`, `HttpStreamThrowable`, and `UploadedFileThrowable`. A
`catch` clause that names `HttpMessageThrowable` therefore covers a URI failure,
a header failure, a stream failure, and an uploaded file failure as well.

Three exceptions carry a response, and the request handler reads them outside
debug mode.

| Exception                       | Carries                                          |
| :------------------------------ | :----------------------------------------------- |
| `HttpResponseException`         | A status code, headers, and a nullable response  |
| `HttpNotFoundResponseException` | The same, with `StatusCode.NOT_FOUND` as default |
| `HttpRedirectResponseException` | The same, for a redirect                         |

Throw one of the three from a route handler to end the request with a response.
Every other throwable reaches the `ThrowableCaught` stage as a 500 response.

Warning: neither sentence holds in debug mode. The debug branch runs before the
handler reads the type of the throwable, so it wraps every throwable and ends
the request. The request handler section above describes that branch.

The [throwable component](../throwable/README.md) describes the hierarchy.
