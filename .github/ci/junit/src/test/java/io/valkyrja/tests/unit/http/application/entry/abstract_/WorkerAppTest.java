/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.data.HttpConfig;
import io.valkyrja.http.application.entry.abstract_.WorkerApp;
import io.valkyrja.http.application.kernel.ChildApplication;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestBodyTooLargeException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestIncompleteBodyException;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import io.valkyrja.tests.fixtures.http.application.entry.WorkerAppFixture;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** Test the {@link WorkerApp} entry point. */
final class WorkerAppTest {

    private final WorkerApp entry = new WorkerAppFixture();

    @Test
    void bootstrapReturnsApplicationWithItselfAsSingleton() {
        var app = entry.bootstrap(new HttpConfig());

        assertNotNull(app);
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void bootstrapCallsTheStepsThatASubclassOverrides() {
        var steps = new ArrayList<String>();
        var overriding =
                new WorkerApp() {
                    @Override
                    public void bootstrapThrowableHandler(
                            io.valkyrja.application.kernel.contract.ApplicationContract app,
                            ContainerContract container) {
                        steps.add("throwable handler");
                    }

                    @Override
                    public void bootstrapParentServices(ApplicationContract app) {
                        steps.add("parent services");
                    }
                };

        overriding.bootstrap(new HttpConfig());

        assertEquals(List.of("throwable handler", "parent services"), steps);
    }

    @Test
    void getChildContainerReturnsIsolatedChildContainer() {
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();

        var child = entry.getChildContainer(app, data);

        assertInstanceOf(ChildContainer.class, child);
        assertNotSame(app.getContainer(), child);
    }

    @Test
    void getChildApplicationWrapsChildContainer() {
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var child = entry.getChildContainer(app, data);

        var childApp = entry.getChildApplication(app, child);

        assertInstanceOf(ChildApplication.class, childApp);
        assertSame(child, childApp.getContainer());
        assertNotSame(app, childApp);
    }

    @Test
    void bootstrapChildContainerBindsRequestScopedSingletons() {
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var child = entry.getChildContainer(app, data);
        var childApp = entry.getChildApplication(app, child);

        entry.bootstrapChildContainer(childApp, child);

        assertSame(childApp, child.getSingleton(ApplicationContract.class));
        assertSame(
                childApp,
                child.getSingleton(
                        io.valkyrja.application.kernel.contract.ApplicationContract.class));
        assertSame(child, child.getSingleton(ContainerContract.class));
    }

    @Test
    void dispatchHandlesRunsSendingResponseEmitsThenTerminates() {
        var app = entry.bootstrap(new HttpConfig());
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
        entry.dispatch(app, data, request, emitted::set);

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
        var app = entry.bootstrap(new HttpConfig());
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

        entry.dispatch(app, data, request, emitted -> {});

        verify(sendingResponseHandler).sendingResponse(same(replaced), any());
        verify(responseSentHandler).responseSent(same(replaced), any());
    }

    @Test
    void dispatchTerminatesTheHandlerWithTheRequestThatWasDispatched() {
        var app = entry.bootstrap(new HttpConfig());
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

        entry.dispatch(app, data, request, emitted -> {});

        verify(handler).terminate(same(replaced), any());
        assertFalse(app.getContainer().isSingleton(ServerRequestContract.class));
    }

    @Test
    void dispatchRunsResponseSentEvenWhenTheEmitterThrows() {
        var app = entry.bootstrap(new HttpConfig());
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
                        entry.dispatch(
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
                entry.request(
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

        var server = entry.serverParams("POST", "/p?x=1", "x=1", "HTTP/1.1", "1.2.3.4", headers);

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
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var server =
                entry.serverParams(
                        "POST",
                        "/",
                        null,
                        "HTTP/1.1",
                        null,
                        Map.of("Host", "localhost", "Content-Type", "application/json"));
        var emitted = new AtomicReference<ResponseContract>();

        entry.handle(
                app,
                data,
                () ->
                        RequestFactory.jsonFromGlobals(
                                server, "{\"a\":".getBytes(StandardCharsets.UTF_8)),
                emitted::set);

        assertEquals(StatusCode.BAD_REQUEST, emitted.get().getStatusCode());
    }

    @Test
    void handleAnswers413ToABodyThatIsTooLarge() {
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var emitted = new AtomicReference<ResponseContract>();

        entry.handle(
                app,
                data,
                () -> {
                    throw new HttpRequestBodyTooLargeException("too large");
                },
                emitted::set);

        assertEquals(StatusCode.CONTENT_TOO_LARGE, emitted.get().getStatusCode());
        assertEquals("close", emitted.get().getHeaders().getHeaderLine(HeaderName.CONNECTION));
    }

    @Test
    void readBodyAcceptsABodyAsLargeAsTheLimit() {
        byte[] bytes = {(byte) 0xff, (byte) 0xc3, 0};

        assertArrayEquals(bytes, entry.readBody(new ByteArrayInputStream(bytes), 3, 3));
        assertArrayEquals(bytes, entry.readBody(new ByteArrayInputStream(bytes), -1, 3));
    }

    @Test
    void readBodyRefusesALargerBody() {
        var input = new ByteArrayInputStream(new byte[4]);

        assertThrows(HttpRequestBodyTooLargeException.class, () -> entry.readBody(input, -1, 3));
        assertEquals(0, input.available());
    }

    @Test
    void readBodyKeepsNoBodyWithAContentLengthAboveTheLimit() throws Exception {
        var input = spy(new ByteArrayInputStream(new byte[4]));

        assertThrows(HttpRequestBodyTooLargeException.class, () -> entry.readBody(input, 4, 3));
        verify(input, never()).readNBytes(anyInt());
        assertEquals(0, input.available());
    }

    @Test
    void handleSendsNoAnswerWhereTheClientBreaksOff() {
        var app = entry.bootstrap(new HttpConfig());
        var data = (ContainerData) app.getContainer().getData();
        var emitted = new AtomicReference<ResponseContract>();
        var exception = new HttpRequestIncompleteBodyException("broke off");

        assertSame(
                exception,
                assertThrows(
                        HttpRequestIncompleteBodyException.class,
                        () ->
                                entry.handle(
                                        app,
                                        data,
                                        () -> {
                                            throw exception;
                                        },
                                        emitted::set)));
        assertNull(emitted.get());
    }

    @Test
    void getHeaderLinesGivesALineForEachCookieOnly() {
        assertEquals(
                List.of("a=1", "b=2"),
                entry.getHeaderLines(new Header("SET-COOKIE", "a=1", "", "b=2")));
        assertEquals(
                List.of("no-cache, no-store"),
                entry.getHeaderLines(new Header("Cache-Control", "no-cache", "no-store")));
    }

    @Test
    void getBodyBytesGivesTheWholeBodyAfterARead() {
        var response = Response.create("Café", StatusCode.OK, new HeaderCollection());
        response.getBody().getContents();

        assertArrayEquals("Café".getBytes(StandardCharsets.UTF_8), entry.getBodyBytes(response));
        assertArrayEquals("Café".getBytes(StandardCharsets.UTF_8), entry.getBodyBytes(response));
    }

    @Test
    void getBodyBytesGivesBytesThatAreNotText() {
        var bytes = new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00};
        var response = new Response();
        response.getBody().writeBytes(bytes);

        assertArrayEquals(bytes, entry.getBodyBytes(response));
    }

    @Test
    void getBodyBytesDoesNotRewindABodyThatCannotSeek() {
        var body = mock(StreamContract.class);
        when(body.isSeekable()).thenReturn(false);
        when(body.getBytes()).thenReturn(new byte[] {(byte) 0xff});
        var response = mock(ResponseContract.class);
        when(response.getBody()).thenReturn(body);

        assertArrayEquals(new byte[] {(byte) 0xff}, entry.getBodyBytes(response));
        verify(body, never()).rewind();
    }

    @Test
    void serverParamsKeepsEachValueOfANameInTwoCases() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-Name", "a");
        headers.put("x-name", "b");

        var server = entry.serverParams("GET", "/", null, "HTTP/1.1", null, headers);

        assertEquals("a, b", server.get("HTTP_X_NAME"));
    }

    @Test
    void serverParamsOmitsBlankQueryString() {
        var server = entry.serverParams("GET", "/", "", "HTTP/1.1", "1.2.3.4", Map.of());

        assertFalse(server.containsKey("QUERY_STRING"));
        assertTrue(server.containsKey("REMOTE_ADDR"));
    }

    @Test
    void serverParamsOmitsNullQueryStringAndRemoteAddr() {
        var server = entry.serverParams("GET", "/", null, "HTTP/1.1", null, Map.of());

        assertFalse(server.containsKey("QUERY_STRING"));
        assertFalse(server.containsKey("REMOTE_ADDR"));
    }

    @Test
    void getRequestReturnsServerRequest() {
        assertNotNull(entry.getRequest());
    }

    @Test
    void bootstrapParentServicesIsNoOp() {
        var app = entry.bootstrap(new HttpConfig());

        // Base implementation is a no-op — invoked for coverage, must not throw.
        entry.bootstrapParentServices(app);
    }

    @Test
    void abstractClassIsInstantiableBySubclass() {
        var instance = new WorkerApp() {};

        assertInstanceOf(WorkerApp.class, instance);
    }

    @Test
    void dispatchResolvesServicesAgainstTheRequestScopedApplication() {
        var app = entry.bootstrap(new HttpConfig());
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

        entry.dispatch(app, data, mock(ServerRequestContract.class), response -> {});

        assertInstanceOf(ChildApplication.class, resolved.get());
    }
}
