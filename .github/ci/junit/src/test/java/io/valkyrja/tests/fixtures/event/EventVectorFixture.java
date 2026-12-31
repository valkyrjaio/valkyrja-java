/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.event;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.event.data.Listener;
import io.valkyrja.event.data.contract.ListenerContract;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.jspecify.annotations.Nullable;

/** Maps the neutral event ids of the event vectors to fixture classes, and projects listeners. */
public final class EventVectorFixture {

    private static final Map<String, Class<?>> EVENTS = events();

    private EventVectorFixture() {}

    /** Get the fixture class of a neutral event id. */
    public static Class<?> eventClass(@Nullable Object id) {
        Class<?> eventClass = id instanceof String name ? EVENTS.get(name) : null;

        if (eventClass == null) {
            throw new VectorConsumerErrorFixture("No fixture class maps the event id " + id);
        }

        return eventClass;
    }

    /** Get the neutral event id of a fixture class. */
    public static String eventId(Class<?> eventClass) {
        for (Map.Entry<String, Class<?>> entry : EVENTS.entrySet()) {
            if (entry.getValue() == eventClass) {
                return entry.getKey();
            }
        }

        throw new VectorConsumerErrorFixture("No event id maps the class " + eventClass.getName());
    }

    /** Create a new event of a neutral event id. */
    public static Object makeEvent(@Nullable Object id) {
        return switch (String.valueOf(id)) {
            case "plain-event" -> new EventFixture();
            case "other-event" -> new OtherEventFixture();
            case "unknown-event" -> new UnknownEventFixture();
            case "collectable-event" -> new DispatchCollectableEventFixture();
            case "stoppable-event" -> new StoppableEventFixture();
            case "unstopped-event" -> new NonStoppingStoppableEventFixture();
            case "not-an-event" -> new NotAnEventFixture();
            default ->
                    throw new VectorConsumerErrorFixture("No fixture class maps the event " + id);
        };
    }

    /** Create the event that a spec of the form {"event": id} names. */
    public static Object makeEventFromSpec(@Nullable Object spec) {
        return makeEvent(map(spec).get("event"));
    }

    /** Create a listener from a spec of the form {"event": id, "name": name}. */
    public static Listener makeListener(
            @Nullable Object spec,
            BiFunction<ContainerContract, Map<String, Object>, Object> handler) {
        Map<String, @Nullable Object> values = map(spec);

        return new Listener(
                eventClass(values.get("event")), String.valueOf(values.get("name")), handler);
    }

    /** Create a listener whose handler returns nothing. */
    public static Listener makeListener(@Nullable Object spec) {
        return makeListener(spec, (container, arguments) -> null);
    }

    /** Project a listener to {name, eventId}. */
    public static Map<String, Object> projectListener(ListenerContract listener) {
        Map<String, Object> projected = new LinkedHashMap<>();
        projected.put("name", listener.getName());
        projected.put("eventId", eventId(listener.getEventId()));

        return projected;
    }

    /** Project listeners, in order, to a list of {name, eventId}. */
    public static List<Map<String, Object>> projectListeners(
            Collection<? extends ListenerContract> listeners) {
        List<Map<String, Object>> projected = new ArrayList<>();

        for (ListenerContract listener : listeners) {
            projected.add(projectListener(listener));
        }

        return projected;
    }

    /** Get a vector value as a map of named values. */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> map(@Nullable Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no map where the test reads one");
        }

        return (Map<String, @Nullable Object>) map;
    }

    /** Get a vector value as a list. */
    @SuppressWarnings("unchecked")
    public static List<@Nullable Object> list(@Nullable Object value) {
        if (!(value instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no list where the test reads one");
        }

        return (List<@Nullable Object>) list;
    }

    /** Build the fixture class of each neutral event id. */
    private static Map<String, Class<?>> events() {
        Map<String, Class<?>> events = new LinkedHashMap<>();
        events.put("plain-event", EventFixture.class);
        events.put("other-event", OtherEventFixture.class);
        events.put("unknown-event", UnknownEventFixture.class);
        events.put("collectable-event", DispatchCollectableEventFixture.class);
        events.put("stoppable-event", StoppableEventFixture.class);
        events.put("unstopped-event", NonStoppingStoppableEventFixture.class);
        events.put("not-an-event", NotAnEventFixture.class);

        return events;
    }
}
