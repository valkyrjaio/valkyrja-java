/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.http.application.entry.netty;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.channel.Channel;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.application.entry.netty.NettyApp;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import io.valkyrja.tests.fixtures.http.application.entry.HttpSmokeClientFixture;
import io.valkyrja.tests.fixtures.http.application.entry.WorkerAppProbeFixture;
import java.net.InetSocketAddress;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Smoke test for the {@link NettyApp} adapter over a real Netty pipeline.
 *
 * <p>Drives the adapter's own {@link NettyApp#server} — the exact pipeline the blocking {@code
 * run(...)} builds — on an ephemeral port, then confirms a full round trip: the adapter marshals
 * the incoming request (captured through the probe) and emits the framework response back through
 * the channel (the distinctive status and body are read off the socket). Closing the returned
 * channel shuts the event loops down.
 */
@Timeout(20)
final class NettyAppSmokeTest {

    @Test
    void serverMarshalsTheRequestAndEmitsTheResponse() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response = HttpSmokeClientFixture.get(port);

            assertTrue(response.startsWith("HTTP/"), response);
            assertTrue(response.contains(" " + WorkerAppProbeFixture.STATUS + " "), response);
            assertTrue(response.contains(WorkerAppProbeFixture.BODY), response);
            assertTrue(
                    response.toLowerCase(Locale.ROOT)
                            .contains(WorkerAppProbeFixture.HEADER.toLowerCase(Locale.ROOT)),
                    response);
            assertEquals(WorkerAppProbeFixture.COOKIES, HttpSmokeClientFixture.cookies(response));

            ServerRequestContract request = probe.capturedRequest();
            assertNotNull(request, "the adapter did not dispatch the incoming request");
            assertEquals(RequestMethod.GET, request.getMethod());
            assertEquals("/", request.getUri().getPath());
            assertEquals("1", request.getQueryParams().get("probe"));
        } finally {
            channel.close().sync();
        }
    }

    @Test
    void serverAnswersAHeaderWithANumberAsItsName() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response =
                    HttpSmokeClientFixture.send(
                            port,
                            "GET / HTTP/1.1\r\nHost: localhost\r\n123: a\r\nConnection: close\r\n\r\n");

            assertTrue(response.contains(" " + WorkerAppProbeFixture.STATUS + " "), response);

            ServerRequestContract request = probe.capturedRequest();
            assertNotNull(request, "the adapter did not dispatch the incoming request");
            assertEquals("a", request.getHeaders().getHeaderLine("123"));
        } finally {
            channel.close().sync();
        }
    }

    @Test
    void serverReadsEveryByteOfTheRequestBody() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response =
                    HttpSmokeClientFixture.send(
                            port,
                            "POST / HTTP/1.1\r\nHost: localhost\r\nContent-Length: 4\r\nConnection: close\r\n\r\n\u0089P\u00ff\0");

            assertTrue(response.contains(" " + WorkerAppProbeFixture.STATUS + " "), response);

            ServerRequestContract request = probe.capturedRequest();
            assertNotNull(request, "the adapter did not dispatch the incoming request");
            assertArrayEquals(
                    new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00},
                    request.getBody().getBytes());
        } finally {
            channel.close().sync();
        }
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "PROPFIND / HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n",
                "get / HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n",
                "GET / HTTP/1.1\r\nHost: bad host\r\nConnection: close\r\n\r\n",
                "GET / HTTP/1.1\r\nHost: user@localhost\r\nConnection: close\r\n\r\n",
                "GET / HTTP/1.1\r\nHost: localhost\r\nhost: other\r\nConnection: close\r\n\r\n",
                "GET / HTTP/1.1\r\nHost: localhost\r\nBad Name: a\r\nConnection: close\r\n\r\n",
                "POST / HTTP/1.1\r\nHost: localhost\r\nContent-Length: abc\r\nConnection: close\r\n\r\n",
                "POST / HTTP/1.1\r\nHost: localhost\r\nContent-Type: multipart/form-data\r\nContent-Length: 4\r\nConnection: close\r\n\r\nbody",
                "POST / HTTP/1.1\r\nHost: localhost\r\nContent-Length: 99999999999999999999\r\nConnection: close\r\n\r\n"
            })
    void serverAnswersBadRequestAndGoesOn(String request) throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response = HttpSmokeClientFixture.send(port, request);

            assertTrue(response.startsWith("HTTP/1.1 400 "), response);
            assertNull(probe.capturedRequest(), "the adapter dispatched an invalid request");

            String next = HttpSmokeClientFixture.get(port);

            assertTrue(next.contains(" " + WorkerAppProbeFixture.STATUS + " "), next);
        } finally {
            channel.close().sync();
        }
    }

    @Test
    void serverAcceptsABodyAsLargeAsTheLimit() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel =
                new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set, 1024));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            HttpSmokeClientFixture.sendBody(port, 1024, false);

            ServerRequestContract request = probe.capturedRequest();
            assertNotNull(request, "the adapter did not dispatch the incoming request");
            assertEquals(1024, request.getBody().getBytes().length);
        } finally {
            channel.close().sync();
        }
    }

    @ParameterizedTest
    @CsvSource({"1025, false", "1025, true", "16777216, false", "16777216, true"})
    void serverAnswersALargerBodyWithContentTooLargeAndGoesOn(int size, boolean chunked)
            throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel =
                new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set, 1024));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response = HttpSmokeClientFixture.sendBody(port, size, chunked);

            assertTrue(response.startsWith("HTTP/1.1 413 "), response);
            assertNull(
                    probe.capturedRequest(), "the adapter dispatched a request that is too large");

            String next = HttpSmokeClientFixture.get(port);

            assertTrue(next.contains(" " + WorkerAppProbeFixture.STATUS + " "), next);
        } finally {
            channel.close().sync();
        }
    }

    @Test
    void serverSendsNoAnswerWhereTheClientBreaksOff() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyApp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerAppProbeFixture probe = WorkerAppProbeFixture.bind(appRef.get());
            int port = ((InetSocketAddress) channel.localAddress()).getPort();

            String response =
                    HttpSmokeClientFixture.breakOff(
                            port,
                            "POST / HTTP/1.1\r\nHost: localhost\r\nContent-Length: 10\r\n\r\nabc");

            assertEquals("", response);
            assertNull(
                    probe.capturedRequest(), "the adapter dispatched a request that did not end");
        } finally {
            channel.close().sync();
        }
    }

    @Test
    void serverTakesTheHostOfAFullUriTarget() throws Exception {
        AtomicReference<ApplicationContract> appRef = new AtomicReference<>();

        Channel channel = new NettyHttp().server(EntryConfigFixture.httpOnPort(0, appRef::set));
        try {
            WorkerHttpProbeFixture probe = WorkerHttpProbeFixture.bind(appRef.get());

            String response =
                    HttpSmokeClientFixture.send(
                            ((InetSocketAddress) channel.localAddress()).getPort(),
                            "GET http://shop.example:8080/cart?probe=1 HTTP/1.1\r\nHost: other.example\r\nConnection: close\r\n\r\n");

            assertTrue(response.contains(" " + WorkerHttpProbeFixture.STATUS + " "), response);

            ServerRequestContract request = probe.capturedRequest();
            assertNotNull(request, "the adapter did not dispatch the incoming request");
            assertEquals(
                    "http://shop.example:8080/cart?probe=1", UriFactory.toString(request.getUri()));
            assertEquals("shop.example:8080", request.getHeaders().getHeaderLine("Host"));
            assertEquals("1", request.getQueryParams().get("probe"));
        } finally {
            channel.close().sync();
        }
    }
}
