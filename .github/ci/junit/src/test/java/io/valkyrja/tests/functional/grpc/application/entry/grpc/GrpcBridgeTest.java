/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.grpc.application.entry.grpc;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.grpc.Attributes;
import io.grpc.Context;
import io.grpc.Grpc;
import io.grpc.HandlerRegistry;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerMethodDefinition;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.application.data.GrpcConfig;
import io.valkyrja.grpc.application.entry.abstract_.WorkerApp;
import io.valkyrja.grpc.application.entry.grpc.GrpcBridge;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.message.call.ServiceCall;
import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.cancellation.CancellationToken;
import io.valkyrja.grpc.message.deadline.Deadline;
import io.valkyrja.grpc.message.enum_.AddressType;
import io.valkyrja.grpc.message.enum_.CancellationReason;
import io.valkyrja.grpc.message.metadata.Metadata;
import io.valkyrja.grpc.message.metadata.contract.MetadataContract;
import io.valkyrja.grpc.message.peer.Peer;
import io.valkyrja.grpc.message.peer.contract.PeerContract;
import io.valkyrja.grpc.message.response.ServiceResponse;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.message.status.Status;
import io.valkyrja.grpc.server.handler.contract.ServiceHandlerContract;
import io.valkyrja.tests.fixtures.grpc.GreeterComponentProviderFixture;
import io.valkyrja.tests.fixtures.grpc.application.entry.WorkerAppFixture;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.net.ssl.SSLSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

/** Test the {@link GrpcBridge} grpc-java translation layer. */
final class GrpcBridgeTest {

    private final WorkerApp entry = new WorkerAppFixture();

    private GrpcConfig config() {
        return config(1000);
    }

    private GrpcConfig config(int maxInboundMessages) {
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
                maxInboundMessages,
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

    @SuppressWarnings("unchecked")
    private ServerCall<byte[], byte[]> mockCall() {
        ServerCall<byte[], byte[]> call = mock(ServerCall.class);
        // io.grpc.ServerCall.isReady() is concrete and returns true; a mock would answer false and
        // hold every outbound drain on the flow-control gate. Tests that exercise the gate restub
        // it themselves.
        when(call.isReady()).thenReturn(true);
        return call;
    }

    private ServerCall<byte[], byte[]> mockCall(SocketAddressAndSession attributes) {
        ServerCall<byte[], byte[]> call = mockCall();
        Attributes.Builder builder = Attributes.newBuilder();
        if (attributes.remote() != null) {
            builder.set(Grpc.TRANSPORT_ATTR_REMOTE_ADDR, attributes.remote());
        }
        if (attributes.session() != null) {
            builder.set(Grpc.TRANSPORT_ATTR_SSL_SESSION, attributes.session());
        }
        when(call.getAttributes()).thenReturn(builder.build());
        return call;
    }

    private record SocketAddressAndSession(InetSocketAddress remote, SSLSession session) {}

    /** A latch fired when the call is closed, for awaiting a pipeline that runs off-thread. */
    private CountDownLatch closeLatch(ServerCall<byte[], byte[]> call) {
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        return closed;
    }

    @Test
    void registryLookupBuildsAByteMethodDefinition() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();

        HandlerRegistry registry = GrpcBridge.registry(entry, app, data);
        ServerMethodDefinition<?, ?> definition =
                registry.lookupMethod("pkg.Greeter/SayHello", null);

        assertNotNull(definition);
        assertEquals("pkg.Greeter/SayHello", definition.getMethodDescriptor().getFullMethodName());
    }

    @Test
    void buildCallCarriesHeadersDeadlineTokenAndPeer() {
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 4242), null));
        io.grpc.Metadata headers = new io.grpc.Metadata();
        headers.put(
                io.grpc.Metadata.Key.of("authorization", io.grpc.Metadata.ASCII_STRING_MARSHALLER),
                "token");

        ServiceCallContract serviceCall =
                GrpcBridge.buildCall(
                        call,
                        headers,
                        "pkg.Svc/M",
                        List.of("a".getBytes(StandardCharsets.UTF_8)),
                        new CancellationToken());

        assertEquals("/pkg.Svc/M", serviceCall.getMethod());
        assertEquals("token", serviceCall.getMetadata().get("authorization"));
        assertNotNull(serviceCall.getPeer());
        assertTrue(serviceCall.getMessages().iterator().hasNext());
    }

    @Test
    void peerReportsTlsAndIpv4() {
        ServerCall<byte[], byte[]> call =
                mockCall(
                        new SocketAddressAndSession(
                                new InetSocketAddress("1.2.3.4", 80), mock(SSLSession.class)));

        PeerContract peer = GrpcBridge.peer(call);

        assertEquals(AddressType.IPV4, peer.getAddressType());
        assertEquals("tls", peer.getAuthContext().getType());
    }

    @Test
    void peerReportsInsecureIpv6() throws Exception {
        ServerCall<byte[], byte[]> call =
                mockCall(
                        new SocketAddressAndSession(
                                new InetSocketAddress(InetAddress.getByName("::1"), 80), null));

        PeerContract peer = GrpcBridge.peer(call);

        assertEquals(AddressType.IPV6, peer.getAddressType());
        assertEquals("insecure", peer.getAuthContext().getType());
    }

    @Test
    void peerReportsUnknownAddressTypeForAnUnresolvedAddress() {
        ServerCall<byte[], byte[]> call =
                mockCall(
                        new SocketAddressAndSession(
                                InetSocketAddress.createUnresolved("host", 80), null));

        assertEquals(AddressType.UNKNOWN, GrpcBridge.peer(call).getAddressType());
    }

    @Test
    void wireCancellationFiresTheTokenOffTheSerializedListenerPath() {
        Context.CancellableContext context = Context.current().withCancellation();
        CancellationToken token = new CancellationToken();

        GrpcBridge.wireCancellation(token, context);
        context.cancel(new RuntimeException("client gone"));

        assertTrue(token.isCancelled());
        assertEquals(CancellationReason.CLIENT_CANCELLED, token.getReason());
    }

    @Test
    void peerReportsUnknownAddressTypeForANullRemote() {
        ServerCall<byte[], byte[]> call = mockCall(new SocketAddressAndSession(null, null));

        assertEquals(AddressType.UNKNOWN, GrpcBridge.peer(call).getAddressType());
    }

    @Test
    void cancellationReasonClassifiesDeadlineExpiryVersusClientCancel() {
        assertEquals(
                CancellationReason.DEADLINE_EXCEEDED,
                GrpcBridge.cancellationReason(io.grpc.Deadline.after(-1, TimeUnit.SECONDS)));
        assertEquals(
                CancellationReason.CLIENT_CANCELLED,
                GrpcBridge.cancellationReason(io.grpc.Deadline.after(1, TimeUnit.HOURS)));
        assertEquals(CancellationReason.CLIENT_CANCELLED, GrpcBridge.cancellationReason(null));
    }

    @Test
    void deadlineIsNoneWithoutAContextDeadline() {
        assertTrue(GrpcBridge.deadline().getRemaining().compareTo(Duration.ofDays(3650)) > 0);
    }

    @Test
    void deadlineReflectsAContextDeadline() throws Exception {
        var executor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
        try {
            Deadline deadline =
                    Context.current()
                            .withDeadline(io.grpc.Deadline.after(5, TimeUnit.SECONDS), executor)
                            .call(GrpcBridge::deadline);

            assertTrue(deadline.getRemaining().compareTo(Duration.ofMinutes(1)) < 0);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void writeSendsHeadersMessagesStatusAndDetails() {
        ServerCall<byte[], byte[]> call = mockCall();
        ServiceCallContract serviceCall = ServiceCall.unary("/pkg.Svc/M", "req");
        ServiceResponse response =
                (ServiceResponse)
                        ServiceResponse.of(
                                        Status.internal(
                                                "boom", "detail".getBytes(StandardCharsets.UTF_8)))
                                .withMessages(List.of("hi".getBytes(StandardCharsets.UTF_8)))
                                .withInitialMetadata(new Metadata().with("x", "v"));

        ArgumentCaptor<io.grpc.Metadata> trailers = ArgumentCaptor.forClass(io.grpc.Metadata.class);
        GrpcBridge.write(call, serviceCall, response);

        verify(call).sendHeaders(any());
        verify(call).sendMessage(any());
        verify(call)
                .close(
                        argThat(status -> status.getCode() == io.grpc.Status.Code.INTERNAL),
                        trailers.capture());
        assertTrue(trailers.getValue().keys().contains("grpc-status-details-bin"));
    }

    @Test
    void writeOverwritesAHandlerSetStatusDetailsTrailer() {
        ServerCall<byte[], byte[]> call = mockCall();
        ServiceCallContract serviceCall = ServiceCall.unary("/pkg.Svc/M", "req");
        ServiceResponse response =
                (ServiceResponse)
                        ServiceResponse.of(
                                        Status.internal(
                                                "boom",
                                                "authoritative".getBytes(StandardCharsets.UTF_8)))
                                .withTrailingMetadata(
                                        new Metadata()
                                                .with(
                                                        "grpc-status-details-bin",
                                                        "handler-set"
                                                                .getBytes(StandardCharsets.UTF_8)));

        ArgumentCaptor<io.grpc.Metadata> trailers = ArgumentCaptor.forClass(io.grpc.Metadata.class);
        GrpcBridge.write(call, serviceCall, response);
        verify(call).close(any(), trailers.capture());

        List<byte[]> details = new java.util.ArrayList<>();
        trailers.getValue()
                .getAll(
                        io.grpc.Metadata.Key.of(
                                "grpc-status-details-bin", io.grpc.Metadata.BINARY_BYTE_MARSHALLER))
                .forEach(details::add);
        // Only the Status's own details survive; the handler-set duplicate was discarded.
        assertEquals(1, details.size());
        assertArrayEquals("authoritative".getBytes(StandardCharsets.UTF_8), details.get(0));
    }

    /** A response carrying {@code count} one-byte outbound messages. */
    private ServiceResponseContract fanoutResponse(int count) {
        List<Object> messages = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            messages.add(new byte[] {(byte) i});
        }

        return ServiceResponse.ok().withMessages(messages);
    }

    /** A call whose cancellation token has already fired. */
    private ServiceCallContract cancelledCall() {
        CancellationToken token = new CancellationToken();
        token.cancel(CancellationReason.CLIENT_CANCELLED);

        return new ServiceCall(
                "/pkg.Svc/M",
                new Metadata(),
                Deadline.none(),
                token,
                Peer.insecure("unknown"),
                List.of());
    }

    @Test
    @Timeout(10)
    void writeHoldsTheDrainWhileTheTransportIsFullAndResumesWhenItDrains()
            throws InterruptedException {
        ServerCall<byte[], byte[]> call = mockCall();
        AtomicBoolean ready = new AtomicBoolean(false);
        when(call.isReady()).thenAnswer(invocation -> ready.get());
        when(call.isCancelled()).thenReturn(false);

        // Headers precede the drain, so once they are out the writer is inside the gate.
        CountDownLatch headersSent = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            headersSent.countDown();
                            return null;
                        })
                .when(call)
                .sendHeaders(any());
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        Thread writer =
                Thread.ofVirtual()
                        .start(
                                () ->
                                        GrpcBridge.write(
                                                call,
                                                ServiceCall.unary("/pkg.Svc/M", "req"),
                                                fanoutResponse(3)));

        // The peer has stopped reading: not one message reaches the wire, and the call stays open.
        assertTrue(headersSent.await(5, TimeUnit.SECONDS));
        verify(call, never()).sendMessage(any());
        verify(call, never()).close(any(), any());

        // The transport drains; the held writer resumes and finishes the response.
        ready.set(true);

        assertTrue(closed.await(5, TimeUnit.SECONDS));
        writer.join();
        verify(call, times(3)).sendMessage(any());
    }

    @Test
    @Timeout(10)
    void writeStopsTheDrainOnceTheCallIsGoneRatherThanWaitingOnADeadTransport() {
        ServerCall<byte[], byte[]> call = mockCall();
        when(call.isReady()).thenReturn(false);
        when(call.isCancelled()).thenReturn(true);

        GrpcBridge.write(call, ServiceCall.unary("/pkg.Svc/M", "req"), fanoutResponse(3));

        // Nothing to write into, so nothing is written — but the call is still closed normally.
        verify(call, never()).sendMessage(any());
        verify(call).close(any(), any());
    }

    @Test
    @Timeout(10)
    void writeStopsTheDrainWhenTheWritingThreadIsInterrupted() throws InterruptedException {
        ServerCall<byte[], byte[]> call = mockCall();
        CountDownLatch held = new CountDownLatch(1);
        when(call.isReady())
                .thenAnswer(
                        invocation -> {
                            held.countDown();
                            return false;
                        });
        when(call.isCancelled()).thenReturn(false);

        Thread writer =
                Thread.ofVirtual()
                        .start(
                                () ->
                                        GrpcBridge.write(
                                                call,
                                                ServiceCall.unary("/pkg.Svc/M", "req"),
                                                fanoutResponse(3)));

        assertTrue(held.await(5, TimeUnit.SECONDS));
        writer.interrupt();
        writer.join();

        verify(call, never()).sendMessage(any());
        verify(call).close(any(), any());
    }

    @Test
    @Timeout(10)
    void writeStillExitsTheDrainEarlyOnCancellationWithAWritableTransport() {
        // A writable transport, so only the per-message cancellation check can stop the drain —
        // the flow-control gate must not have displaced it.
        ServerCall<byte[], byte[]> call = mockCall();
        when(call.isCancelled()).thenReturn(false);

        GrpcBridge.write(call, cancelledCall(), fanoutResponse(3));

        verify(call).sendHeaders(any());
        verify(call, never()).sendMessage(any());
        verify(call).close(any(), any());
    }

    @Test
    @Timeout(10)
    void bufferedHalfCloseReturnsWhileTheHeldDrainAwaitsReadiness() throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        AtomicBoolean ready = new AtomicBoolean(false);
        when(call.isReady()).thenAnswer(invocation -> ready.get());
        when(call.isCancelled()).thenReturn(false);

        CountDownLatch headersSent = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            headersSent.countDown();
                            return null;
                        })
                .when(call)
                .sendHeaders(any());
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Fanout")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("req".getBytes(StandardCharsets.UTF_8));
        // Returns straight away: the pipeline runs on its own thread, so a drain held by an
        // unwritable transport cannot pin the caller. Were it still inline, this would not return
        // until readiness is restored below — which only a later call on this thread can do.
        listener.onHalfClose();

        // Fanout yields three messages; none of them reach a transport that cannot take them, and
        // the call is still open with the writer held.
        assertTrue(headersSent.await(5, TimeUnit.SECONDS));
        verify(call, never()).sendMessage(any());
        verify(call, never()).close(any(), any());

        // onReady is deliverable now that no handler occupies the serialized listener path.
        ready.set(true);
        listener.onReady();

        assertTrue(closed.await(5, TimeUnit.SECONDS));
        verify(call, times(3)).sendMessage(any());
    }

    @Test
    @Timeout(10)
    void streamingHoldsEmitsUntilTheListenerSignalsReadiness() throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        AtomicBoolean ready = new AtomicBoolean(false);
        when(call.isReady()).thenAnswer(invocation -> ready.get());
        when(call.isCancelled()).thenReturn(false);

        CountDownLatch headersSent = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            headersSent.countDown();
                            return null;
                        })
                .when(call)
                .sendHeaders(any());
        CountDownLatch echoed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            echoed.countDown();
                            return null;
                        })
                .when(call)
                .sendMessage(any());
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));

        // The echo opened the stream, then parked on the gate — its reply is still unwritten.
        assertTrue(headersSent.await(5, TimeUnit.SECONDS));
        verify(call, never()).sendMessage(any());

        // The transport drains and the listener reports it, releasing the handler's virtual thread.
        ready.set(true);
        listener.onReady();

        assertTrue(echoed.await(5, TimeUnit.SECONDS));
        listener.onHalfClose();
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        verify(call).sendMessage(any());
    }

    @Test
    @Timeout(10)
    void streamingDropsEmitsOnceTheCallIsGone() throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        when(call.isReady()).thenReturn(false);
        when(call.isCancelled()).thenReturn(true);

        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));
        listener.onHalfClose();

        // The handler unwinds and the call closes; the emit is dropped, not written to a dead
        // stream.
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        verify(call, never()).sendMessage(any());
    }

    @Test
    void toAndFromGrpcMetadataCarryAsciiAndBinary() {
        Metadata metadata =
                (Metadata)
                        new Metadata()
                                .with("x", "v")
                                .with("y-bin", "binary".getBytes(StandardCharsets.UTF_8));

        io.grpc.Metadata grpcMetadata = GrpcBridge.toGrpcMetadata(metadata);
        assertTrue(grpcMetadata.keys().contains("x"));
        assertTrue(grpcMetadata.keys().contains("y-bin"));

        MetadataContract roundTrip = GrpcBridge.fromGrpcMetadata(grpcMetadata);
        assertEquals("v", roundTrip.get("x"));
        assertArrayEquals(
                "binary".getBytes(StandardCharsets.UTF_8), (byte[]) roundTrip.get("y-bin"));
    }

    @Test
    void byteMarshallerRoundTrips() throws Exception {
        byte[] bytes = "payload".getBytes(StandardCharsets.UTF_8);

        try (InputStream stream = GrpcBridge.ByteMarshaller.INSTANCE.stream(bytes)) {
            assertArrayEquals(bytes, stream.readAllBytes());
        }
        assertArrayEquals(
                bytes,
                GrpcBridge.ByteMarshaller.INSTANCE.parse(new java.io.ByteArrayInputStream(bytes)));
    }

    @Test
    void byteMarshallerParseWrapsIoException() throws IOException {
        try (InputStream failing =
                new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("boom");
                    }
                }) {
            assertThrows(
                    java.io.UncheckedIOException.class,
                    () -> GrpcBridge.ByteMarshaller.INSTANCE.parse(failing));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"pkg.Greeter/Missing", "pkg.Greeter/Echo"})
    @Timeout(10)
    void handlerDispatchesThroughTheEntryThatItReceives(String method) throws InterruptedException {
        CountDownLatch bootstrapped = new CountDownLatch(1);
        WorkerApp overriding =
                new WorkerApp() {
                    @Override
                    public void bootstrapChildContainer(
                            ApplicationContract app, ContainerContract container) {
                        super.bootstrapChildContainer(app, container);
                        bootstrapped.countDown();
                    }
                };
        ApplicationContract app = overriding.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        CountDownLatch closed = closeLatch(call);

        GrpcBridge.handler(overriding, app, data, method)
                .startCall(call, new io.grpc.Metadata())
                .onHalfClose();

        assertTrue(bootstrapped.await(5, TimeUnit.SECONDS));
        assertTrue(closed.await(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(10)
    void handlerBuffersUnderFlowControlAndDispatchesOnHalfClose() throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        CountDownLatch closed = closeLatch(call);

        ServerCallHandler<byte[], byte[]> handler =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Missing");
        ServerCall.Listener<byte[]> listener = handler.startCall(call, new io.grpc.Metadata());
        listener.onMessage("ignored".getBytes(StandardCharsets.UTF_8));
        listener.onHalfClose();
        // The pipeline runs on its own thread, so await the close before asserting on it.
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        listener.onCancel();

        verify(call, org.mockito.Mockito.atLeastOnce()).request(1);
        // The unknown method dispatches to UNIMPLEMENTED — closed, no message written.
        verify(call)
                .close(
                        argThat(status -> status.getCode() == io.grpc.Status.Code.UNIMPLEMENTED),
                        any());
        verify(call, never()).sendMessage(any());
    }

    @Test
    void handlerRejectsWhenTheInboundBufferOverflows() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call = mockCall();

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/SayHello")
                        .startCall(call, new io.grpc.Metadata());
        for (int i = 0; i <= 1000; i++) {
            listener.onMessage(new byte[] {1});
        }
        // Any further delivery after the overflow-close must be ignored, not re-close the call.
        listener.onMessage(new byte[] {1});
        // A half-close after the overflow must not run the pipeline against the closed call.
        listener.onHalfClose();

        // Closed exactly once (RESOURCE_EXHAUSTED) — the post-reject message did not close again.
        verify(call, times(1))
                .close(
                        argThat(
                                status ->
                                        status.getCode() == io.grpc.Status.Code.RESOURCE_EXHAUSTED),
                        any());
        verify(call, never()).sendHeaders(any());
    }

    @Test
    void handlerHonorsAConfiguredInboundLimit() {
        // A GrpcConfig with a lower maxInboundMessages rejects sooner than the 1000 default.
        ApplicationContract app = entry.bootstrap(config(2));
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call = mockCall();

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/SayHello")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage(new byte[] {1});
        listener.onMessage(new byte[] {1});
        listener.onMessage(new byte[] {1});

        verify(call)
                .close(
                        argThat(
                                status ->
                                        status.getCode() == io.grpc.Status.Code.RESOURCE_EXHAUSTED),
                        any());
    }

    @Test
    @Timeout(10)
    void handlerBuffersAClientStreamingMethodRatherThanStreamingIt() throws InterruptedException {
        // Client-streaming (not bidirectional) takes the buffered path: buffer, dispatch on
        // half-close, write one response.
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        CountDownLatch closed = closeLatch(call);

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Collect")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));
        listener.onMessage("b".getBytes(StandardCharsets.UTF_8));
        listener.onHalfClose();
        assertTrue(closed.await(5, TimeUnit.SECONDS));

        verify(call).sendHeaders(any());
        verify(call).sendMessage(any());
        verify(call).close(argThat(status -> status.getCode() == io.grpc.Status.Code.OK), any());
    }

    @Test
    @Timeout(5)
    void streamingOnCancelCompletesTheInboundSoTheWorkerThreadFinishes()
            throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));

        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        // Cancel before any message: the inbound completes, the echo handler's read loop ends, and
        // the worker thread finishes and closes the call rather than hanging on the deadline.
        listener.onCancel();

        assertTrue(closed.await(5, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(5)
    void streamingRequestsTheHighWaterUpFrontAndRefillsOnePerDrainedMessage()
            throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config(1000));
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));

        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));
        listener.onMessage("b".getBytes(StandardCharsets.UTF_8));
        listener.onMessage("c".getBytes(StandardCharsets.UTF_8));
        listener.onHalfClose();

        assertTrue(closed.await(5, TimeUnit.SECONDS));
        // One up-front request for the whole high-water window, then one refill per drained
        // message.
        // That is what keeps the inbound queue bounded — it never grows past maxInboundMessages.
        verify(call).request(1000);
        verify(call, times(3)).request(1);
    }

    @Test
    @Timeout(5)
    void streamingCancelMidStreamAfterAMessageUnwindsTheHandlerAndCloses()
            throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));

        CountDownLatch echoed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            echoed.countDown();
                            return null;
                        })
                .when(call)
                .sendMessage(any());
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));
        // Wait until the handler has drained and echoed "a" — it is now mid-stream, parked on the
        // next read — then cancel before half-close.
        assertTrue(echoed.await(5, TimeUnit.SECONDS));
        listener.onCancel();

        // The inbound completes, the handler unwinds, and the call closes — exactly one echo sent.
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        verify(call).sendMessage(any());
    }

    @Test
    @Timeout(5)
    void handlerStreamsBidirectionallyEchoingEachMessageThroughAWorkerThread()
            throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));

        // The echo runs on a per-call virtual thread; latch on close to await its completion.
        CountDownLatch closed = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            closed.countDown();
                            return null;
                        })
                .when(call)
                .close(any(), any());

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/Echo")
                        .startCall(call, new io.grpc.Metadata());
        listener.onMessage("a".getBytes(StandardCharsets.UTF_8));
        listener.onMessage("b".getBytes(StandardCharsets.UTF_8));
        listener.onHalfClose();

        assertTrue(closed.await(5, TimeUnit.SECONDS));
        // Headers committed once at open, each inbound echoed back, closed OK.
        verify(call).sendHeaders(any());
        verify(call, times(2)).sendMessage(any());
        verify(call).close(argThat(status -> status.getCode() == io.grpc.Status.Code.OK), any());
    }

    @Test
    void isNotInstantiablePublicly() throws Exception {
        var constructor = GrpcBridge.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertNotNull(constructor.newInstance());
    }

    @Test
    void handlerRequestsOneMessageAtATime() {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServerCall<byte[], byte[]> call = mockCall();

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, "pkg.Greeter/SayHello")
                        .startCall(call, new io.grpc.Metadata());
        verify(call, times(1)).request(1);

        listener.onMessage(new byte[] {1});
        verify(call, times(2)).request(1);
    }

    @Test
    @Timeout(10)
    void onCancelCancelsTheTokenOfABufferedCall() throws InterruptedException {
        ServiceCallContract serviceCall =
                callSeenByTheHandler("pkg.Greeter/SayHello", ServerCall.Listener::onCancel);

        assertEquals(
                CancellationReason.CLIENT_CANCELLED, serviceCall.getCancellation().getReason());
    }

    @Test
    @Timeout(10)
    void onCancelCancelsTheTokenOfAStreamingCall() throws InterruptedException {
        ServiceCallContract serviceCall =
                callSeenByTheHandler("pkg.Greeter/Echo", ServerCall.Listener::onCancel);

        assertEquals(
                CancellationReason.CLIENT_CANCELLED, serviceCall.getCancellation().getReason());
    }

    @Test
    @Timeout(10)
    void aCancelledContextCancelsTheTokenWithoutTheListener() throws Exception {
        Context.CancellableContext context = Context.current().withCancellation();

        ServiceCallContract serviceCall =
                context.call(
                        () ->
                                callSeenByTheHandler(
                                        "pkg.Greeter/SayHello", listener -> context.cancel(null)));

        assertEquals(
                CancellationReason.CLIENT_CANCELLED, serviceCall.getCancellation().getReason());
    }

    /**
     * Start a call, let a stubbed handler receive it, then run {@code afterDispatch} against the
     * listener.
     */
    private ServiceCallContract callSeenByTheHandler(
            String method, Consumer<ServerCall.Listener<byte[]>> afterDispatch)
            throws InterruptedException {
        ApplicationContract app = entry.bootstrap(config());
        ContainerData data = (ContainerData) app.getContainer().getData();
        ServiceHandlerContract handler = mock(ServiceHandlerContract.class);
        when(handler.handle(any())).thenReturn(ServiceResponse.ok());
        when(handler.send(any(), any())).thenReturn(ServiceResponse.ok());
        app.getContainer().setSingleton(ServiceHandlerContract.class, handler);
        ServerCall<byte[], byte[]> call =
                mockCall(new SocketAddressAndSession(new InetSocketAddress("1.2.3.4", 80), null));
        CountDownLatch closed = closeLatch(call);

        ServerCall.Listener<byte[]> listener =
                GrpcBridge.handler(entry, app, data, method)
                        .startCall(call, new io.grpc.Metadata());
        listener.onHalfClose();
        assertTrue(closed.await(5, TimeUnit.SECONDS));

        ArgumentCaptor<ServiceCallContract> received =
                ArgumentCaptor.forClass(ServiceCallContract.class);
        verify(handler).handle(received.capture());
        assertFalse(received.getValue().getCancellation().isCancelled());

        afterDispatch.accept(listener);

        return received.getValue();
    }
}
