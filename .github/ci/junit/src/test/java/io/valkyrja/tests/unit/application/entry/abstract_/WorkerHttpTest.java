/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.entry.abstract_.WorkerHttp;
import io.valkyrja.application.kernel.ChildApplication;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/**
 * Test the {@link WorkerHttp} entry point.
 *
 * <p>Java static methods are not polymorphic, so the PHP {@code WorkerHttpClass} subclass-override
 * fixture does not translate. Instead the decomposed static lifecycle methods are exercised
 * directly, with the request handler and sending-response handler stubbed as contracts.
 */
final class WorkerHttpTest {

    @Test
    void bootstrapReturnsApplicationWithItselfAsSingleton() {
        var app = WorkerHttp.bootstrap(new HttpConfig());

        assertNotNull(app);
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void getChildContainerReturnsIsolatedChildContainer() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();

        var child = WorkerHttp.getChildContainer(app, data);

        assertInstanceOf(ChildContainer.class, child);
        assertNotSame(app.getContainer(), child);
    }

    @Test
    void getChildApplicationWrapsChildContainer() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var child = WorkerHttp.getChildContainer(app, data);

        var childApp = WorkerHttp.getChildApplication(app, child);

        assertInstanceOf(ChildApplication.class, childApp);
        assertSame(child, childApp.getContainer());
        assertNotSame(app, childApp);
    }

    @Test
    void bootstrapChildContainerBindsRequestScopedSingletons() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var child = WorkerHttp.getChildContainer(app, data);
        var childApp = WorkerHttp.getChildApplication(app, child);

        WorkerHttp.bootstrapChildContainer(childApp, child);

        assertSame(childApp, child.getSingleton(ApplicationContract.class));
        assertSame(child, child.getSingleton(ContainerContract.class));
    }

    @Test
    void dispatchHandlesRunsSendingResponseEmitsThenTerminates() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var handler = mock(RequestHandlerContract.class);
        var sendingResponseHandler = mock(SendingResponseHandlerContract.class);
        var request = mock(ServerRequestContract.class);
        var handled = mock(ResponseContract.class);
        var sent = mock(ResponseContract.class);
        when(handler.handle(request)).thenReturn(handled);
        when(sendingResponseHandler.sendingResponse(request, handled)).thenReturn(sent);
        app.getContainer().setSingleton(RequestHandlerContract.class, handler);
        app.getContainer()
                .setSingleton(SendingResponseHandlerContract.class, sendingResponseHandler);
        var data = (ContainerData) app.getContainer().getData();

        AtomicReference<ResponseContract> emitted = new AtomicReference<>();
        WorkerHttp.dispatch(app, data, request, emitted::set);

        // The response emitted through the runtime is the one returned by the SendingResponse
        // stage.
        assertSame(sent, emitted.get());
        // Order: handle, then SendingResponse, then emit (implicit via emitted), then ResponseSent.
        InOrder order = inOrder(handler, sendingResponseHandler);
        order.verify(handler).handle(request);
        order.verify(sendingResponseHandler).sendingResponse(request, handled);
        order.verify(handler).terminate(request, sent);
        // The parent application is never replaced by the request-scoped child.
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void dispatchGivesTheSendingResponseStageTheRequestThatWasDispatched() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var requestReceivedHandler = mock(RequestReceivedHandlerContract.class);
        var sendingResponseHandler = mock(SendingResponseHandlerContract.class);
        var responseSentHandler = mock(ResponseSentHandlerContract.class);
        var router = mock(RouterContract.class);
        var request = mock(ServerRequestContract.class);
        var replaced = mock(ServerRequestContract.class);
        var response = mock(ResponseContract.class);
        when(requestReceivedHandler.requestReceived(request))
                .thenReturn(new RequestReceivedResult(replaced, null));
        when(router.dispatch(replaced)).thenReturn(response);
        when(sendingResponseHandler.sendingResponse(any(), any())).thenReturn(response);
        var container = app.getContainer();
        container.setSingleton(RequestReceivedHandlerContract.class, requestReceivedHandler);
        container.setSingleton(SendingResponseHandlerContract.class, sendingResponseHandler);
        container.setSingleton(ResponseSentHandlerContract.class, responseSentHandler);
        container.setSingleton(RouterContract.class, router);
        var data = (ContainerData) container.getData();

        WorkerHttp.dispatch(app, data, request, emitted -> {});

        verify(sendingResponseHandler).sendingResponse(same(replaced), any());
        verify(responseSentHandler).responseSent(same(replaced), any());
    }

    @Test
    void dispatchTerminatesTheHandlerWithTheRequestThatWasDispatched() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var handler = mock(RequestHandlerContract.class);
        var request = mock(ServerRequestContract.class);
        var replaced = mock(ServerRequestContract.class);
        // A publish callback runs in the child container, so the parent stays as it is.
        Consumer<ContainerContract> publish =
                child -> {
                    when(handler.handle(request))
                            .thenAnswer(
                                    invocation -> {
                                        child.setSingleton(ServerRequestContract.class, replaced);

                                        return mock(ResponseContract.class);
                                    });
                    child.setSingleton(RequestHandlerContract.class, handler);
                };
        app.getContainer()
                .setFromData(
                        new ContainerData(
                                Map.of(),
                                Map.of(RequestHandlerContract.class, publish),
                                Map.of(),
                                Map.of()));
        var data = (ContainerData) app.getContainer().getData();

        WorkerHttp.dispatch(app, data, request, emitted -> {});

        verify(handler).terminate(same(replaced), any());
        assertFalse(app.getContainer().isSingleton(ServerRequestContract.class));
    }

    @Test
    void dispatchRunsResponseSentEvenWhenTheEmitterThrows() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var handler = mock(RequestHandlerContract.class);
        var sendingResponseHandler = mock(SendingResponseHandlerContract.class);
        var request = mock(ServerRequestContract.class);
        var handled = mock(ResponseContract.class);
        var sent = mock(ResponseContract.class);
        when(handler.handle(request)).thenReturn(handled);
        when(sendingResponseHandler.sendingResponse(request, handled)).thenReturn(sent);
        app.getContainer().setSingleton(RequestHandlerContract.class, handler);
        app.getContainer()
                .setSingleton(SendingResponseHandlerContract.class, sendingResponseHandler);
        var data = (ContainerData) app.getContainer().getData();

        // A native emit that blows up must not skip ResponseSent, or per-request resources leak and
        // observers never see the request complete.
        assertThrows(
                IllegalStateException.class,
                () ->
                        WorkerHttp.dispatch(
                                app,
                                data,
                                request,
                                response -> {
                                    throw new IllegalStateException("emit failed");
                                }));

        verify(handler).terminate(request, sent);
    }

    @Test
    void requestBuildsServerRequestWithMethodQueryAndBody() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Host", "example.com");

        var request =
                WorkerHttp.request(
                        "GET",
                        "/path?a=1",
                        "a=1",
                        "HTTP/1.1",
                        "1.2.3.4",
                        headers,
                        "hello".getBytes(StandardCharsets.UTF_8));

        assertEquals(RequestMethod.GET, request.getMethod());
        assertEquals("/path", request.getUri().getPath());
        assertEquals("1", request.getQueryParams().get("a"));
        assertEquals("hello", request.getBody().getContents());
    }

    @Test
    void serverParamsFoldsHeadersAndOptionalParts() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Host", "example.com");
        headers.put("Content-Type", "text/plain");
        headers.put("Content-Length", "5");

        var server =
                WorkerHttp.serverParams("POST", "/p?x=1", "x=1", "HTTP/1.1", "1.2.3.4", headers);

        assertEquals("POST", server.get("REQUEST_METHOD"));
        assertEquals("/p?x=1", server.get("REQUEST_URI"));
        assertEquals("HTTP/1.1", server.get("SERVER_PROTOCOL"));
        assertEquals("x=1", server.get("QUERY_STRING"));
        assertEquals("1.2.3.4", server.get("REMOTE_ADDR"));
        assertEquals("example.com", server.get("HTTP_HOST"));
        assertEquals("text/plain", server.get("CONTENT_TYPE"));
        assertEquals("5", server.get("CONTENT_LENGTH"));
    }

    @Test
    void handleAnswers400ToAJsonBodyThatIsNotValid() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var server =
                WorkerHttp.serverParams(
                        "POST",
                        "/",
                        null,
                        "HTTP/1.1",
                        null,
                        Map.of("Host", "localhost", "Content-Type", "application/json"));
        var emitted = new AtomicReference<ResponseContract>();

        WorkerHttp.handle(
                app,
                data,
                () ->
                        RequestFactory.jsonFromGlobals(
                                server, "{\"a\":".getBytes(StandardCharsets.UTF_8)),
                emitted::set);

        assertEquals(StatusCode.BAD_REQUEST, emitted.get().getStatusCode());
    }

    @Test
    void getHeaderLinesGivesALineForEachCookieOnly() {
        assertEquals(
                List.of("a=1", "b=2"),
                WorkerHttp.getHeaderLines(new Header("SET-COOKIE", "a=1", "", "b=2")));
        assertEquals(
                List.of("no-cache, no-store"),
                WorkerHttp.getHeaderLines(new Header("Cache-Control", "no-cache", "no-store")));
    }

    @Test
    void getBodyBytesGivesTheWholeBodyAfterARead() {
        var response = Response.create("Café", StatusCode.OK, new HeaderCollection());
        response.getBody().getContents();

        assertArrayEquals(
                "Café".getBytes(StandardCharsets.UTF_8), WorkerHttp.getBodyBytes(response));
        assertArrayEquals(
                "Café".getBytes(StandardCharsets.UTF_8), WorkerHttp.getBodyBytes(response));
    }

    @Test
    void getBodyBytesGivesBytesThatAreNotText() {
        var bytes = new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00};
        var response = new Response();
        response.getBody().writeBytes(bytes);

        assertArrayEquals(bytes, WorkerHttp.getBodyBytes(response));
    }

    @Test
    void getBodyBytesDoesNotRewindABodyThatCannotSeek() {
        var body = mock(StreamContract.class);
        when(body.isSeekable()).thenReturn(false);
        when(body.getBytes()).thenReturn(new byte[] {(byte) 0xff});
        var response = mock(ResponseContract.class);
        when(response.getBody()).thenReturn(body);

        assertArrayEquals(new byte[] {(byte) 0xff}, WorkerHttp.getBodyBytes(response));
        verify(body, never()).rewind();
    }

    @Test
    void serverParamsKeepsEachValueOfANameInTwoCases() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-Name", "a");
        headers.put("x-name", "b");

        var server = WorkerHttp.serverParams("GET", "/", null, "HTTP/1.1", null, headers);

        assertEquals("a, b", server.get("HTTP_X_NAME"));
    }

    @Test
    void serverParamsOmitsBlankQueryString() {
        var server = WorkerHttp.serverParams("GET", "/", "", "HTTP/1.1", "1.2.3.4", Map.of());

        assertFalse(server.containsKey("QUERY_STRING"));
        assertTrue(server.containsKey("REMOTE_ADDR"));
    }

    @Test
    void serverParamsOmitsNullQueryStringAndRemoteAddr() {
        var server = WorkerHttp.serverParams("GET", "/", null, "HTTP/1.1", null, Map.of());

        assertFalse(server.containsKey("QUERY_STRING"));
        assertFalse(server.containsKey("REMOTE_ADDR"));
    }

    @Test
    void getRequestReturnsServerRequest() {
        assertNotNull(WorkerHttp.getRequest());
    }

    @Test
    void bootstrapParentServicesIsNoOp() {
        var app = WorkerHttp.bootstrap(new HttpConfig());

        // Base implementation is a no-op — invoked for coverage, must not throw.
        WorkerHttp.bootstrapParentServices(app);
    }

    @Test
    void abstractClassIsInstantiableBySubclass() {
        var instance = new WorkerHttp() {};

        assertInstanceOf(WorkerHttp.class, instance);
    }

    @Test
    void dispatchResolvesServicesAgainstTheRequestScopedApplication() {
        var app = WorkerHttp.bootstrap(new HttpConfig());
        var handler = mock(RequestHandlerContract.class);
        when(handler.handle(any())).thenReturn(mock(ResponseContract.class));
        var sendingResponseHandler = mock(SendingResponseHandlerContract.class);
        when(sendingResponseHandler.sendingResponse(any(), any()))
                .thenReturn(mock(ResponseContract.class));
        app.getContainer()
                .setSingleton(SendingResponseHandlerContract.class, sendingResponseHandler);

        AtomicReference<ApplicationContract> resolved = new AtomicReference<>();
        // The child container publishes the request handler itself, as it does for a provider.
        var data =
                new ContainerData(
                        Map.of(),
                        Map.of(
                                RequestHandlerContract.class,
                                container -> {
                                    resolved.set(container.getSingleton(ApplicationContract.class));
                                    container.setSingleton(RequestHandlerContract.class, handler);
                                }),
                        Map.of(),
                        Map.of());

        WorkerHttp.dispatch(app, data, mock(ServerRequestContract.class), response -> {});

        assertInstanceOf(ChildApplication.class, resolved.get());
    }
}
