/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.event.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.throwable.exception.ContainerInvalidReferenceException;
import io.valkyrja.event.collection.ListenerCollection;
import io.valkyrja.event.data.Listener;
import io.valkyrja.event.data.contract.ListenerContract;
import io.valkyrja.event.dispatcher.EventDispatcher;
import io.valkyrja.event.throwable.exception.EventInvalidEventException;
import io.valkyrja.tests.fixtures.event.ArgumentsCapableEventFixture;
import io.valkyrja.tests.fixtures.event.DispatchCollectableEventFixture;
import io.valkyrja.tests.fixtures.event.EventFixture;
import io.valkyrja.tests.fixtures.event.EventVectorFixture;
import io.valkyrja.tests.fixtures.event.NonStoppingStoppableEventFixture;
import io.valkyrja.tests.fixtures.event.StoppableEventFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class EventDispatcherTest {

    private final AtomicBoolean dispatched = new AtomicBoolean(false);

    private Listener listener(Class<?> eventId, String name) {
        BiFunction<ContainerContract, Map<String, Object>, Object> handler =
                (container, arguments) -> {
                    dispatched.set(true);
                    return "test";
                };
        return new Listener(eventId, name, handler);
    }

    /** A container that binds every event this test dispatches by its binding key. */
    private Container container() {
        var container = new Container();
        container.bind(
                DispatchCollectableEventFixture.class,
                (c, arguments) -> new DispatchCollectableEventFixture());
        container.bind(
                ArgumentsCapableEventFixture.class,
                (c, arguments) -> new ArgumentsCapableEventFixture());
        return container;
    }

    private EventDispatcher dispatcherWith(ListenerCollection collection) {
        return new EventDispatcher(collection, container());
    }

    @Test
    void dispatchInvokesListenersAndCollectsResults() {
        var collection = new ListenerCollection();
        collection.addListener(listener(DispatchCollectableEventFixture.class, "listener"));
        var dispatcher = dispatcherWith(collection);

        var event =
                (DispatchCollectableEventFixture)
                        dispatcher.dispatch(new DispatchCollectableEventFixture());
        var byId =
                (DispatchCollectableEventFixture)
                        dispatcher.dispatchById(DispatchCollectableEventFixture.class, Map.of());

        assertTrue(dispatched.get());
        assertEquals(List.of("test"), event.getDispatches());
        assertEquals(List.of("test"), byId.getDispatches());

        // Three listeners → three dispatches.
        collection.addListener(listener(DispatchCollectableEventFixture.class, "listener2"));
        collection.addListener(listener(DispatchCollectableEventFixture.class, "listener3"));
        var multi =
                (DispatchCollectableEventFixture)
                        dispatcher.dispatch(new DispatchCollectableEventFixture());
        assertEquals(List.of("test", "test", "test"), multi.getDispatches());
    }

    @Test
    void dispatchIfHasListeners() {
        var collection = new ListenerCollection();
        var dispatcher = dispatcherWith(collection);
        var event = new DispatchCollectableEventFixture();

        // No listeners → event returned unchanged, callback never runs.
        assertSame(event, dispatcher.dispatchIfHasListeners(event));
        assertInstanceOf(
                DispatchCollectableEventFixture.class,
                dispatcher.dispatchByIdIfHasListeners(
                        DispatchCollectableEventFixture.class, Map.of()));
        assertFalse(dispatched.get());

        collection.addListener(listener(DispatchCollectableEventFixture.class, "listener"));

        var dispatchedEvent =
                (DispatchCollectableEventFixture)
                        dispatcher.dispatchIfHasListeners(new DispatchCollectableEventFixture());
        var dispatchedById =
                (DispatchCollectableEventFixture)
                        dispatcher.dispatchByIdIfHasListeners(
                                DispatchCollectableEventFixture.class, Map.of());

        assertTrue(dispatched.get());
        assertEquals(List.of("test"), dispatchedEvent.getDispatches());
        assertEquals(List.of("test"), dispatchedById.getDispatches());
    }

    @Test
    void stoppableEventStopsAfterFirstListener() {
        var collection = new ListenerCollection();
        collection.addListener(listener(StoppableEventFixture.class, "listener"));
        collection.addListener(listener(StoppableEventFixture.class, "listener2"));
        collection.addListener(listener(StoppableEventFixture.class, "listener3"));
        var dispatcher = dispatcherWith(collection);

        var event = (StoppableEventFixture) dispatcher.dispatch(new StoppableEventFixture());

        // Three listeners, but propagation stops after the first dispatch.
        assertEquals(List.of("test"), event.getDispatches());
    }

    @Test
    void dispatchListenerOnNonCollectableEventDoesNotCollect() {
        var collection = new ListenerCollection();
        collection.addListener(listener(EventFixture.class, "listener"));
        var dispatcher = dispatcherWith(collection);

        var event = dispatcher.dispatch(new EventFixture());

        assertTrue(dispatched.get());
        assertInstanceOf(EventFixture.class, event);
    }

    @Test
    void dispatchByIdBoundEventResolvesThroughTheBinding() {
        var container = new Container();
        container.bind(EventFixture.class, (c, arguments) -> new EventFixture());
        var dispatcher = new EventDispatcher(new ListenerCollection(), container);

        var result = dispatcher.dispatchById(EventFixture.class, Map.of());

        assertInstanceOf(EventFixture.class, result);
    }

    @Test
    void dispatchByIdUnboundEventThrows() {
        var dispatcher = new EventDispatcher();

        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> dispatcher.dispatchById(EventFixture.class, Map.of()));
    }

    @Test
    void dispatchByIdBindingOfAnotherTypeThrows() {
        var data =
                new ContainerData(
                        Map.of(),
                        Map.of(),
                        Map.of(EventFixture.class, (c, arguments) -> "not an event"),
                        Map.of());
        var dispatcher = new EventDispatcher(new ListenerCollection(), new Container(data));

        var exception =
                assertThrows(
                        EventInvalidEventException.class,
                        () -> dispatcher.dispatchById(EventFixture.class, Map.of()));

        assertEquals(
                "Service with `" + EventFixture.class.getName() + "` is not an event",
                exception.getMessage());
    }

    @Test
    void dispatchByIdArgumentsCapableEventReceivesArguments() {
        var dispatcher = new EventDispatcher(new ListenerCollection(), container());

        var result =
                dispatcher.dispatchById(ArgumentsCapableEventFixture.class, Map.of("key", "value"));

        assertInstanceOf(ArgumentsCapableEventFixture.class, result);
        assertEquals(
                Map.of("key", "value"), ((ArgumentsCapableEventFixture) result).getArguments());
    }

    @Test
    void nonStoppingStoppableEventRunsAllListeners() {
        var collection = new ListenerCollection();
        collection.addListener(listener(NonStoppingStoppableEventFixture.class, "listener"));
        collection.addListener(listener(NonStoppingStoppableEventFixture.class, "listener2"));
        var dispatcher = dispatcherWith(collection);

        var event =
                (NonStoppingStoppableEventFixture)
                        dispatcher.dispatch(new NonStoppingStoppableEventFixture());

        // Propagation is never stopped, so every listener still dispatches.
        assertEquals(List.of("test", "test"), event.getDispatches());
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchVectors() {
        return VectorLoaderFixture.provide("event.dispatcher.event-dispatcher.dispatch");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchVectors")
    void dispatchVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchVector(
                                vectorCase,
                                (dispatcher, event, given) -> dispatcher.dispatch(event),
                                false));
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchIfHasListenersVectors() {
        return VectorLoaderFixture.provide(
                "event.dispatcher.event-dispatcher.dispatch-if-has-listeners");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchIfHasListenersVectors")
    void dispatchIfHasListenersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchVector(
                                vectorCase,
                                (dispatcher, event, given) ->
                                        dispatcher.dispatchIfHasListeners(event),
                                false));
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchListenersVectors() {
        return VectorLoaderFixture.provide("event.dispatcher.event-dispatcher.dispatch-listeners");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchListenersVectors")
    void dispatchListenersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchVector(
                                vectorCase,
                                (dispatcher, event, given) ->
                                        dispatcher.dispatchListeners(
                                                event,
                                                given.get().toArray(new ListenerContract[0])),
                                false));
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchListenerVectors() {
        return VectorLoaderFixture.provide("event.dispatcher.event-dispatcher.dispatch-listener");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchListenerVectors")
    void dispatchListenerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchVector(
                                vectorCase,
                                (dispatcher, event, given) ->
                                        dispatcher.dispatchListener(event, given.get().get(0)),
                                true));
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchByIdVectors() {
        return VectorLoaderFixture.provide("event.dispatcher.event-dispatcher.dispatch-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchByIdVectors")
    void dispatchByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchByIdVector(
                                vectorCase,
                                (dispatcher, eventId) ->
                                        dispatcher.dispatchById(eventId, Map.of())));
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchByIdIfHasListenersVectors() {
        return VectorLoaderFixture.provide(
                "event.dispatcher.event-dispatcher.dispatch-by-id-if-has-listeners");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchByIdIfHasListenersVectors")
    void dispatchByIdIfHasListenersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        runDispatchByIdVector(
                                vectorCase,
                                (dispatcher, eventId) ->
                                        dispatcher.dispatchByIdIfHasListeners(eventId, Map.of())));
    }

    /** Makes one dispatch call with an event and the given listeners of a case. */
    @FunctionalInterface
    private interface DispatchCall {
        Object call(
                EventDispatcher dispatcher, Object event, Supplier<List<ListenerContract>> given);
    }

    /** Makes one dispatch call with an event id. */
    @FunctionalInterface
    private interface DispatchByIdCall {
        Object call(EventDispatcher dispatcher, Class<?> eventId);
    }

    /** What one handler received: the event in its arguments, and the container. */
    private record Received(@Nullable Object event, ContainerContract container) {}

    /**
     * Dispatch the event the input names with a dispatcher that holds the input's listeners, and
     * project the result.
     *
     * @param withReceived Whether to project what each handler received
     */
    private static Map<String, @Nullable Object> runDispatchVector(
            VectorCaseFixture vectorCase, DispatchCall call, boolean withReceived) {
        Map<String, @Nullable Object> input = vectorCase.inputMap();
        var container = new Container();
        List<Received> received = new ArrayList<>();
        List<ListenerContract> listeners = vectorListeners(input.get("listeners"), received);
        Object event = EventVectorFixture.makeEvent(input.get("event"));

        Object result =
                call.call(
                        new EventDispatcher(vectorCollection(listeners), container),
                        event,
                        () -> vectorListeners(input.get("given"), received));

        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("sameEvent", result == event);
        projected.put("dispatches", vectorDispatches(result));

        if (withReceived) {
            projected.put(
                    "receivedEvent",
                    !received.isEmpty() && received.stream().allMatch(r -> r.event() == event));
            projected.put(
                    "receivedContainer",
                    !received.isEmpty()
                            && received.stream().allMatch(r -> r.container() == container));
        }

        return projected;
    }

    /**
     * Dispatch the event id the input names, with a container that binds the input's bindings, and
     * project the result. A case with no "bindings" binds the event id to a new event of that id,
     * the way an application binds its own events.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, @Nullable Object> runDispatchByIdVector(
            VectorCaseFixture vectorCase, DispatchByIdCall call) {
        Map<String, @Nullable Object> input = vectorCase.inputMap();
        var container = new Container();
        List<ListenerContract> listeners =
                vectorListeners(input.get("listeners"), new ArrayList<>());
        Object eventId = input.get("eventId");
        Map<String, @Nullable Object> bindings = new LinkedHashMap<>();
        AtomicReference<@Nullable Object> resolved = new AtomicReference<>();

        if (input.containsKey("bindings")) {
            bindings.putAll(EventVectorFixture.map(input.get("bindings")));
        } else {
            bindings.put(String.valueOf(eventId), eventId);
        }

        for (Map.Entry<String, @Nullable Object> binding : bindings.entrySet()) {
            Object target = binding.getValue();

            container.bind(
                    (Class<Object>) EventVectorFixture.eventClass(binding.getKey()),
                    (c, arguments) -> {
                        Object event = EventVectorFixture.makeEvent(target);
                        resolved.set(event);

                        return event;
                    });
        }

        Object result =
                call.call(
                        new EventDispatcher(vectorCollection(listeners), container),
                        EventVectorFixture.eventClass(eventId));

        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("eventId", EventVectorFixture.eventId(result.getClass()));
        projected.put("returnsTheResolvedEvent", result == resolved.get());
        projected.put("dispatches", vectorDispatches(result));

        return projected;
    }

    /**
     * Create listeners from vector specs whose handler records what it received and returns the
     * spec's "returns".
     */
    private static List<ListenerContract> vectorListeners(
            @Nullable Object specs, List<Received> received) {
        List<ListenerContract> listeners = new ArrayList<>();

        for (Object spec : EventVectorFixture.list(specs)) {
            Object returns = EventVectorFixture.map(spec).get("returns");

            listeners.add(
                    EventVectorFixture.makeListener(
                            spec,
                            (container, arguments) -> {
                                received.add(new Received(arguments.get("event"), container));

                                return returns;
                            }));
        }

        return listeners;
    }

    /** Create a collection that holds the listeners, in order. */
    private static ListenerCollection vectorCollection(List<ListenerContract> listeners) {
        var collection = new ListenerCollection();

        for (ListenerContract listener : listeners) {
            collection.addListener(listener);
        }

        return collection;
    }

    /** Project what an event collected, or null for an event that collects nothing. */
    private static @Nullable List<Object> vectorDispatches(Object event) {
        return switch (event) {
            case DispatchCollectableEventFixture collectable -> collectable.getDispatches();
            case StoppableEventFixture stoppable -> stoppable.getDispatches();
            case NonStoppingStoppableEventFixture unstopped -> unstopped.getDispatches();
            default -> null;
        };
    }
}
