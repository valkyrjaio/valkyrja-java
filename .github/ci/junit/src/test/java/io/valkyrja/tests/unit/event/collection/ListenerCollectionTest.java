/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.event.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.event.collection.ListenerCollection;
import io.valkyrja.event.data.EventData;
import io.valkyrja.event.data.Listener;
import io.valkyrja.event.data.contract.ListenerContract;
import io.valkyrja.tests.fixtures.event.EventFixture;
import io.valkyrja.tests.fixtures.event.EventVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class ListenerCollectionTest {

    private static final BiFunction<ContainerContract, Map<String, Object>, Object> HANDLER =
            (container, arguments) -> null;

    private static Listener listener(String name) {
        return new Listener(EventFixture.class, name, HANDLER);
    }

    @Test
    void getDataEmptyThenPopulated() {
        var collection = new ListenerCollection();

        var empty = collection.getData();
        assertTrue(empty.listeners().isEmpty());
        assertTrue(empty.events().isEmpty());

        var listener = listener("listener");
        collection.addListener(listener);

        var data = collection.getData();
        assertSame(listener, data.listeners().get("listener"));
        assertEquals(Map.of(EventFixture.class, Map.of("listener", "listener")), data.events());
        assertEquals(Map.of("listener", listener), collection.getListeners());
        assertEquals(List.of(EventFixture.class), collection.getEvents());
        assertEquals(
                Map.of(EventFixture.class, Map.of("listener", listener)),
                collection.getEventsWithListeners());
        assertEquals(
                Map.of("listener", listener), collection.getListenersForEvent(new EventFixture()));
        assertEquals(
                Map.of("listener", listener),
                collection.getListenersForEventById(EventFixture.class));
    }

    @Test
    void setFromDataReplacesState() {
        var listener = listener("listener");
        var listener2 = listener("listener2");
        var data =
                new EventData(
                        Map.of(
                                EventFixture.class,
                                Map.of("listener", "listener", "listener2", "listener2")),
                        Map.of("listener", listener, "listener2", listener2));

        var collection = new ListenerCollection();
        collection.setFromData(data);

        assertEquals(2, collection.getListeners().size());
        assertSame(listener, collection.getListeners().get("listener"));
        assertSame(listener2, collection.getListeners().get("listener2"));
        assertEquals(List.of(EventFixture.class), collection.getEvents());
        assertTrue(
                collection.getListenersForEventById(EventFixture.class).containsKey("listener2"));

        // Re-setting with empty data must REPLACE (clear), not merge.
        collection.setFromData(new EventData());

        assertTrue(collection.getListeners().isEmpty());
        assertTrue(collection.getEvents().isEmpty());
        assertTrue(collection.getEventsWithListeners().isEmpty());
        assertTrue(collection.getListenersForEvent(new EventFixture()).isEmpty());
        assertTrue(collection.getListenersForEventById(EventFixture.class).isEmpty());
    }

    @Test
    void addAndRemoveListenerVariants() {
        var collection = new ListenerCollection();
        var listener = listener("listener");
        var event = new EventFixture();

        assertFalse(collection.hasListener(listener));
        assertFalse(collection.hasListenerById("listener"));
        assertFalse(collection.hasListenersForEvent(event));
        assertFalse(collection.hasListenersForEventById(EventFixture.class));

        collection.addListener(listener);
        assertTrue(collection.hasListener(listener));
        assertTrue(collection.hasListenerById("listener"));
        assertTrue(collection.hasListenersForEvent(event));
        assertTrue(collection.hasListenersForEventById(EventFixture.class));

        collection.removeListener(listener);
        assertFalse(collection.hasListenerById("listener"));

        collection.addListener(listener);
        collection.removeListenerById("listener");
        assertFalse(collection.hasListenerById("listener"));

        collection.setListenersForEvent(event, listener);
        assertTrue(collection.hasListenersForEvent(event));

        collection.removeListenersForEvent(event);
        assertFalse(collection.hasListenersForEvent(event));

        collection.setListenersForEventById(EventFixture.class, listener);
        assertTrue(collection.hasListenersForEventById(EventFixture.class));

        collection.removeListenersForEventById(EventFixture.class);
        assertFalse(collection.hasListenersForEventById(EventFixture.class));
    }

    @Test
    void getListenersForUnknownEventIsEmpty() {
        var collection = new ListenerCollection();

        assertTrue(collection.getListenersForEventById(EventFixture.class).isEmpty());
    }

    @Test
    void removeListenersForUnknownEventIsNoOp() {
        var collection = new ListenerCollection();

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> collection.removeListenersForEventById(EventFixture.class));
    }

    @Test
    void emptyEventEntryReportsNoListeners() {
        var collection = new ListenerCollection();
        collection.setFromData(new EventData(Map.of(EventFixture.class, Map.of()), Map.of()));

        // Event key present but no listener ids → non-null-but-empty branch.
        assertFalse(collection.hasListenersForEventById(EventFixture.class));
        assertTrue(collection.getListenersForEventById(EventFixture.class).isEmpty());
    }

    @Test
    void getListenersSkipsMissingListenerReferences() {
        var collection = new ListenerCollection();
        collection.setFromData(
                new EventData(Map.of(EventFixture.class, Map.of("ghost", "ghost")), Map.of()));

        // Listener id referenced by the event but absent from the listeners map → skipped.
        assertTrue(collection.getListenersForEventById(EventFixture.class).isEmpty());
    }

    static Stream<Named<VectorCaseFixture>> provideAddListenerVectors() {
        return VectorLoaderFixture.provide("event.collection.listener-collection.add-listener");
    }

    @ParameterizedTest
    @MethodSource("provideAddListenerVectors")
    void addListenerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideGetEventsWithListenersVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.get-events-with-listeners");
    }

    @ParameterizedTest
    @MethodSource("provideGetEventsWithListenersVectors")
    void getEventsWithListenersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideHasListenerByIdVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.has-listener-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideHasListenerByIdVectors")
    void hasListenerByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideHasListenerVectors() {
        return VectorLoaderFixture.provide("event.collection.listener-collection.has-listener");
    }

    @ParameterizedTest
    @MethodSource("provideHasListenerVectors")
    void hasListenerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideHasListenersForEventByIdVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.has-listeners-for-event-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideHasListenersForEventByIdVectors")
    void hasListenersForEventByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideHasListenersForEventVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.has-listeners-for-event");
    }

    @ParameterizedTest
    @MethodSource("provideHasListenersForEventVectors")
    void hasListenersForEventVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideRemoveListenerByIdVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.remove-listener-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideRemoveListenerByIdVectors")
    void removeListenerByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideRemoveListenerVectors() {
        return VectorLoaderFixture.provide("event.collection.listener-collection.remove-listener");
    }

    @ParameterizedTest
    @MethodSource("provideRemoveListenerVectors")
    void removeListenerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideRemoveListenersForEventByIdVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.remove-listeners-for-event-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideRemoveListenersForEventByIdVectors")
    void removeListenersForEventByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideRemoveListenersForEventVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.remove-listeners-for-event");
    }

    @ParameterizedTest
    @MethodSource("provideRemoveListenersForEventVectors")
    void removeListenersForEventVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideSetFromDataVectors() {
        return VectorLoaderFixture.provide("event.collection.listener-collection.set-from-data");
    }

    @ParameterizedTest
    @MethodSource("provideSetFromDataVectors")
    void setFromDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideSetListenersForEventByIdVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.set-listeners-for-event-by-id");
    }

    @ParameterizedTest
    @MethodSource("provideSetListenersForEventByIdVectors")
    void setListenersForEventByIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    static Stream<Named<VectorCaseFixture>> provideSetListenersForEventVectors() {
        return VectorLoaderFixture.provide(
                "event.collection.listener-collection.set-listeners-for-event");
    }

    @ParameterizedTest
    @MethodSource("provideSetListenersForEventVectors")
    void setListenersForEventVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runCollectionSteps(vectorCase));
    }

    /** Run the steps of a case on one collection, and project the result of each step. */
    private static List<@Nullable Object> runCollectionSteps(VectorCaseFixture vectorCase)
            throws Exception {
        var collection = new ListenerCollection();

        return VectorAssertFixture.runVectorSteps(
                vectorCase.steps(),
                (call, args) ->
                        switch (call) {
                            case "addListener" -> {
                                collection.addListener(
                                        EventVectorFixture.makeListener(args.get(0)));
                                yield null;
                            }
                            case "removeListener" -> {
                                collection.removeListener(
                                        EventVectorFixture.makeListener(args.get(0)));
                                yield null;
                            }
                            case "removeListenerById" -> {
                                collection.removeListenerById(String.valueOf(args.get(0)));
                                yield null;
                            }
                            case "hasListener" ->
                                    collection.hasListener(
                                            EventVectorFixture.makeListener(args.get(0)));
                            case "hasListenerById" ->
                                    collection.hasListenerById(String.valueOf(args.get(0)));
                            case "hasListenersForEvent" ->
                                    collection.hasListenersForEvent(
                                            EventVectorFixture.makeEventFromSpec(args.get(0)));
                            case "hasListenersForEventById" ->
                                    collection.hasListenersForEventById(
                                            EventVectorFixture.eventClass(args.get(0)));
                            case "getListenersForEvent" ->
                                    EventVectorFixture.projectListeners(
                                            collection
                                                    .getListenersForEvent(
                                                            EventVectorFixture.makeEventFromSpec(
                                                                    args.get(0)))
                                                    .values());
                            case "getListenersForEventById" ->
                                    EventVectorFixture.projectListeners(
                                            collection
                                                    .getListenersForEventById(
                                                            EventVectorFixture.eventClass(
                                                                    args.get(0)))
                                                    .values());
                            case "setListenersForEvent" -> {
                                collection.setListenersForEvent(
                                        EventVectorFixture.makeEventFromSpec(args.get(0)),
                                        listenersOf(args));
                                yield null;
                            }
                            case "setListenersForEventById" -> {
                                collection.setListenersForEventById(
                                        EventVectorFixture.eventClass(args.get(0)),
                                        listenersOf(args));
                                yield null;
                            }
                            case "removeListenersForEvent" -> {
                                collection.removeListenersForEvent(
                                        EventVectorFixture.makeEventFromSpec(args.get(0)));
                                yield null;
                            }
                            case "removeListenersForEventById" -> {
                                collection.removeListenersForEventById(
                                        EventVectorFixture.eventClass(args.get(0)));
                                yield null;
                            }
                            case "getListeners" ->
                                    EventVectorFixture.projectListeners(
                                            collection.getListeners().values());
                            case "getEvents" -> projectEvents(collection.getEvents());
                            case "getEventsWithListeners" ->
                                    projectEventsWithListeners(collection.getEventsWithListeners());
                            case "getData" -> projectData(collection.getData());
                            case "setFromData" -> {
                                collection.setFromData(eventData(args.get(0)));
                                yield null;
                            }
                            default -> throw VectorAssertFixture.unknownStep(call);
                        });
    }

    /** Create the listeners that follow the event in the arguments of a step. */
    private static ListenerContract[] listenersOf(List<@Nullable Object> args) {
        return args.subList(1, args.size()).stream()
                .map(EventVectorFixture::makeListener)
                .toArray(ListenerContract[]::new);
    }

    /** Project event classes, in order, to their neutral ids. */
    private static List<String> projectEvents(List<Class<?>> events) {
        return events.stream().map(EventVectorFixture::eventId).toList();
    }

    /** Project each event with its listeners, in order. */
    private static List<Map<String, Object>> projectEventsWithListeners(
            Map<Class<?>, Map<String, ListenerContract>> events) {
        List<Map<String, Object>> projected = new ArrayList<>();

        for (Map.Entry<Class<?>, Map<String, ListenerContract>> entry : events.entrySet()) {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("event", EventVectorFixture.eventId(entry.getKey()));
            event.put("listeners", EventVectorFixture.projectListeners(entry.getValue().values()));
            projected.add(event);
        }

        return projected;
    }

    /** Project the data of a collection to {events, listeners}. */
    private static Map<String, Object> projectData(EventData data) {
        Map<String, Object> events = new LinkedHashMap<>();

        for (Map.Entry<Class<?>, Map<String, String>> entry : data.events().entrySet()) {
            events.put(
                    EventVectorFixture.eventId(entry.getKey()),
                    new ArrayList<>(entry.getValue().values()));
        }

        Map<String, Object> projected = new LinkedHashMap<>();
        projected.put("events", events);
        projected.put("listeners", new ArrayList<>(data.listeners().keySet()));

        return projected;
    }

    /** Create the event data that a step argument of the form {events, listeners} names. */
    private static EventData eventData(@Nullable Object spec) {
        Map<String, @Nullable Object> values = EventVectorFixture.map(spec);
        Map<Class<?>, Map<String, String>> events = new LinkedHashMap<>();
        Map<String, ListenerContract> listeners = new LinkedHashMap<>();

        for (Map.Entry<String, @Nullable Object> entry :
                EventVectorFixture.map(values.get("events")).entrySet()) {
            Map<String, String> names = new LinkedHashMap<>();

            for (Object name : EventVectorFixture.list(entry.getValue())) {
                names.put(String.valueOf(name), String.valueOf(name));
            }

            events.put(EventVectorFixture.eventClass(entry.getKey()), names);
        }

        for (Map.Entry<String, @Nullable Object> entry :
                EventVectorFixture.map(values.get("listeners")).entrySet()) {
            listeners.put(entry.getKey(), EventVectorFixture.makeListener(entry.getValue()));
        }

        return new EventData(events, listeners);
    }
}
