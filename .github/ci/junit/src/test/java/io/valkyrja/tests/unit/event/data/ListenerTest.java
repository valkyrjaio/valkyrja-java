/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.event.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.event.data.Listener;
import io.valkyrja.event.data.contract.ListenerContract;
import io.valkyrja.tests.fixtures.event.EventVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class ListenerTest {

    private static final BiFunction<ContainerContract, Map<String, Object>, Object> HANDLER =
            (container, arguments) -> null;

    @Test
    void eventId() {
        var listener = new Listener(ListenerTest.class, "test", HANDLER);

        assertEquals(ListenerTest.class, listener.getEventId());

        var updated = listener.withEventId(Listener.class);

        assertNotSame(listener, updated);
        assertEquals(Listener.class, updated.getEventId());
    }

    @Test
    void name() {
        var listener = new Listener(ListenerTest.class, "test", HANDLER);

        assertEquals("test", listener.getName());

        var updated = listener.withName("test2");

        assertNotSame(listener, updated);
        assertEquals("test2", updated.getName());
    }

    @Test
    void handler() {
        BiFunction<ContainerContract, Map<String, Object>, Object> other =
                (container, arguments) -> "string";
        var listener = new Listener(ListenerTest.class, "test", HANDLER);

        assertSame(HANDLER, listener.getHandler());

        var updated = listener.withHandler(other);

        assertNotSame(listener, updated);
        assertSame(other, updated.getHandler());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("event.data.listener.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> runListenerVector(vectorCase, (listener, with) -> listener, "handler-a"));
    }

    static Stream<Named<VectorCaseFixture>> provideWithEventIdVectors() {
        return VectorLoaderFixture.provide("event.data.listener.with-event-id");
    }

    @ParameterizedTest
    @MethodSource("provideWithEventIdVectors")
    void withEventIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runListenerVector(
                                vectorCase,
                                (listener, with) ->
                                        listener.withEventId(EventVectorFixture.eventClass(with)),
                                "handler-a"));
    }

    static Stream<Named<VectorCaseFixture>> provideWithNameVectors() {
        return VectorLoaderFixture.provide("event.data.listener.with-name");
    }

    @ParameterizedTest
    @MethodSource("provideWithNameVectors")
    void withNameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runListenerVector(
                                vectorCase,
                                (listener, with) -> listener.withName(String.valueOf(with)),
                                "handler-a"));
    }

    static Stream<Named<VectorCaseFixture>> provideWithHandlerVectors() {
        return VectorLoaderFixture.provide("event.data.listener.with-handler");
    }

    @ParameterizedTest
    @MethodSource("provideWithHandlerVectors")
    void withHandlerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runListenerVector(
                                vectorCase,
                                (listener, with) -> listener.withHandler(handler(with)),
                                String.valueOf(vectorCase.inputMap().get("with"))));
    }

    private static final BiFunction<ContainerContract, Map<String, Object>, Object> HANDLER_A =
            (container, arguments) -> "handler-a";

    private static final BiFunction<ContainerContract, Map<String, Object>, Object> HANDLER_B =
            (container, arguments) -> "handler-b";

    /** Get the handler that a neutral handler name names. */
    private static BiFunction<ContainerContract, Map<String, Object>, Object> handler(
            @Nullable Object name) {
        return switch (String.valueOf(name)) {
            case "handler-a" -> HANDLER_A;
            case "handler-b" -> HANDLER_B;
            default -> throw new VectorConsumerErrorFixture("No handler maps the name " + name);
        };
    }

    /**
     * Make a listener from the input, make the call on it, and project the result.
     *
     * @param handlerName The name of the handler that the result must hold
     */
    private static Map<String, Object> runListenerVector(
            VectorCaseFixture vectorCase,
            BiFunction<Listener, @Nullable Object, ListenerContract> call,
            String handlerName) {
        Map<String, @Nullable Object> input = vectorCase.inputMap();
        Class<?> eventId = EventVectorFixture.eventClass(input.get("eventId"));
        String name = String.valueOf(input.get("name"));
        var listener = new Listener(eventId, name, HANDLER_A);
        ListenerContract result = call.apply(listener, input.get("with"));

        Map<String, Object> projected = new LinkedHashMap<>();
        projected.put("eventId", EventVectorFixture.eventId(result.getEventId()));
        projected.put("name", result.getName());
        projected.put("sameHandler", result.getHandler() == handler(handlerName));
        projected.put(
                "originalUnchanged",
                listener.getEventId() == eventId
                        && listener.getName().equals(name)
                        && listener.getHandler() == HANDLER_A);

        return projected;
    }
}
