/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.grpc.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.grpc.application.data.GrpcConfig;
import io.valkyrja.grpc.application.entry.abstract_.WorkerApp;
import io.valkyrja.grpc.application.kernel.ChildApplication;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.message.call.ServiceCall;
import io.valkyrja.grpc.message.cancellation.CancellationToken;
import io.valkyrja.grpc.message.deadline.Deadline;
import io.valkyrja.grpc.message.enum_.StatusCode;
import io.valkyrja.grpc.message.metadata.Metadata;
import io.valkyrja.grpc.message.metadata.contract.MetadataContract;
import io.valkyrja.grpc.message.peer.Peer;
import io.valkyrja.grpc.message.response.ServiceResponse;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.message.stream.InboundMessageStream;
import io.valkyrja.grpc.message.stream.contract.OutboundStreamContract;
import io.valkyrja.grpc.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.grpc.server.handler.contract.ServiceHandlerContract;
import io.valkyrja.tests.fixtures.grpc.GreeterComponentProviderFixture;
import io.valkyrja.tests.fixtures.grpc.GreeterControllerFixture;
import io.valkyrja.tests.fixtures.grpc.application.entry.WorkerAppFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Test the {@link WorkerApp} persistent-worker entry point. */
final class WorkerAppTest {

    private final WorkerApp entry = new WorkerAppFixture();

    private GrpcConfig config() {
        return new GrpcConfig(
                "App",
                System.getProperty("user.dir"),
                "1.0.0",
                "production",
                false,
                "UTC",
                "secret_app_key",
                "app/grpc/provider/data",
                "app.grpc.provider.data",
                50051,
                1000,
                List.of(new GreeterComponentProviderFixture()),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());
    }

    @Test
    void bootstrapThenDispatchWritesResponseBeforeTerminate() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();

        AtomicReference<ServiceResponseContract> written = new AtomicReference<>();
        entry.dispatch(app, data, ServiceCall.unary("/pkg.Greeter/SayHello", "req"), written::set);

        ServiceResponseContract response = written.get();
        assertNotNull(response);
        assertTrue(response.getStatus().isOk());
        assertEquals("hello", response.getMessages().iterator().next());
    }

    @Test
    void dispatchRunsResponseSentEvenWhenTheWriterThrows() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();

        // A wire write that blows up must not skip the ResponseSent stage, or per-call resources
        // leak and observers never see the call complete.
        GreeterControllerFixture.ResponseSentMiddleware.calls.set(0);
        assertThrows(
                IllegalStateException.class,
                () ->
                        entry.dispatch(
                                app,
                                data,
                                ServiceCall.unary("/pkg.Greeter/StreamHellos", "req"),
                                response -> {
                                    throw new IllegalStateException("wire write failed");
                                }));

        assertEquals(1, GreeterControllerFixture.ResponseSentMiddleware.calls.get());
    }

    @Test
    void dispatchIsolatesEachCallInAChildContainer() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();

        AtomicReference<ServiceResponseContract> first = new AtomicReference<>();
        AtomicReference<ServiceResponseContract> second = new AtomicReference<>();
        entry.dispatch(app, data, ServiceCall.unary("/pkg.Greeter/SayHello", "a"), first::set);
        entry.dispatch(app, data, ServiceCall.unary("/pkg.Greeter/Missing", "b"), second::set);

        assertTrue(first.get().getStatus().isOk());
        assertEquals(StatusCode.UNIMPLEMENTED, second.get().getStatus().getCode());
    }

    @Test
    void isInstantiableViaSubclass() {
        assertNotNull(new WorkerApp() {});
    }

    @Test
    void lifecycleHelpersAreReusableStandalone() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();

        var child = entry.getChildContainer(app, data);
        var childApp = entry.getChildApplication(app, child);
        entry.bootstrapChildContainer(childApp, child);

        assertNotNull(
                child.getSingleton(
                        io.valkyrja.grpc.server.handler.contract.ServiceHandlerContract.class));
    }

    @Test
    void dispatchStreamingEchoesInboundAndFiresMiddlewareOnceAtOpenAndClose() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        GreeterControllerFixture.SendingMiddleware.calls.set(0);
        GreeterControllerFixture.ResponseSentMiddleware.calls.set(0);

        InboundMessageStream inbound = new InboundMessageStream();
        inbound.offer("a");
        inbound.offer("b");
        inbound.complete();

        RecordingStream outbound = new RecordingStream();
        entry.dispatchStreaming(app, data, streamingCall("/pkg.Greeter/Echo", inbound), outbound);

        assertEquals(List.of("a", "b"), outbound.messages);
        assertTrue(outbound.headersSent);
        ServiceResponseContract terminal = Objects.requireNonNull(outbound.terminal);
        assertEquals(StatusCode.OK, terminal.getStatus().getCode());
        // SendingResponse once at stream open (first emit), ResponseSent once at close.
        assertEquals(1, GreeterControllerFixture.SendingMiddleware.calls.get());
        assertEquals(1, GreeterControllerFixture.ResponseSentMiddleware.calls.get());
    }

    @Test
    void dispatchStreamingOpensAndClosesEvenWhenTheHandlerEmitsNothing() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        GreeterControllerFixture.SendingMiddleware.calls.set(0);
        GreeterControllerFixture.ResponseSentMiddleware.calls.set(0);

        InboundMessageStream inbound = new InboundMessageStream();
        inbound.complete();

        RecordingStream outbound = new RecordingStream();
        entry.dispatchStreaming(
                app, data, streamingCall("/pkg.Greeter/StreamHellos", inbound), outbound);

        // Nothing emitted, but the stream still opens (headers) and closes, and each stage fires
        // once.
        assertTrue(outbound.messages.isEmpty());
        assertTrue(outbound.headersSent);
        assertNotNull(outbound.terminal);
        assertEquals(1, GreeterControllerFixture.SendingMiddleware.calls.get());
        assertEquals(1, GreeterControllerFixture.ResponseSentMiddleware.calls.get());
    }

    private static java.util.function.Function<
                    java.util.function.Consumer<Object>,
                    io.valkyrja.grpc.message.call.contract.ServiceCallContract>
            streamingCall(String method, InboundMessageStream inbound) {
        return sink ->
                new ServiceCall(
                        method,
                        new Metadata(),
                        Deadline.none(),
                        CancellationToken.never(),
                        Peer.insecure("x"),
                        inbound,
                        sink);
    }

    /** Records what the streaming dispatch pushes to the transport. */
    private static final class RecordingStream implements OutboundStreamContract {
        final List<Object> messages = new ArrayList<>();
        boolean headersSent;
        @Nullable ServiceResponseContract terminal;

        @Override
        public void sendHeaders(MetadataContract initialMetadata) {
            headersSent = true;
        }

        @Override
        public void sendMessage(Object message) {
            messages.add(message);
        }

        @Override
        public void close(ServiceResponseContract terminalResponse) {
            this.terminal = terminalResponse;
        }
    }

    @Test
    void bootstrapResolvesTheRouteCollectionInTheParent() {
        ApplicationContract app = entry.bootstrap(config());

        assertTrue(app.getContainer().isSingletonInstance(RouteCollectionContract.class));
    }

    @Test
    void dispatchResolvesServicesAgainstTheCallScopedApplication() {
        ApplicationContract app = entry.bootstrap(config());
        AtomicReference<ApplicationContract> resolved = new AtomicReference<>();

        entry.dispatch(
                app,
                dataResolvingTheApplication(resolved),
                ServiceCall.unary("/pkg.Greeter/SayHello", "req"),
                response -> {});

        assertInstanceOf(ChildApplication.class, resolved.get());
    }

    @Test
    void bootstrapChildContainerBindsTheSharedAndTheGrpcContracts() {
        var app = entry.bootstrap(config());
        var child = entry.getChildContainer(app, (ContainerData) app.getContainer().getData());
        var childApp = entry.getChildApplication(app, child);

        entry.bootstrapChildContainer(childApp, child);

        assertSame(childApp, child.getSingleton(ApplicationContract.class));
        assertSame(
                childApp,
                child.getSingleton(
                        io.valkyrja.application.kernel.contract.ApplicationContract.class));
        assertEquals(1, childApp.getGrpcProviders().size());
    }

    @Test
    void dispatchStreamingResolvesServicesAgainstTheCallScopedApplication() {
        ApplicationContract app = entry.bootstrap(config());
        AtomicReference<ApplicationContract> resolved = new AtomicReference<>();

        entry.dispatchStreaming(
                app,
                dataResolvingTheApplication(resolved),
                streamingCall("/pkg.Greeter/Echo", new InboundMessageStream()),
                new RecordingStream());

        assertInstanceOf(ChildApplication.class, resolved.get());
    }

    /** Data whose service handler the child container publishes itself, as a provider does. */
    private static ContainerData dataResolvingTheApplication(
            AtomicReference<ApplicationContract> resolved) {
        ServiceHandlerContract handler = mock(ServiceHandlerContract.class);
        when(handler.handle(any())).thenReturn(ServiceResponse.ok());
        when(handler.send(any(), any())).thenReturn(ServiceResponse.ok());

        return new ContainerData(
                Map.of(),
                Map.of(
                        ServiceHandlerContract.class,
                        container -> {
                            resolved.set(container.getSingleton(ApplicationContract.class));
                            container.setSingleton(ServiceHandlerContract.class, handler);
                        }),
                Map.of(),
                Map.of());
    }
}
