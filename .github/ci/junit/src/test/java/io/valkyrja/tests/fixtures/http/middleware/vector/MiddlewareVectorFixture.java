/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.middleware.vector;

import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.http.middleware.abstract_.VectorMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Builds the container and the middleware lists that the http middleware vectors name. */
public final class MiddlewareVectorFixture {

    private MiddlewareVectorFixture() {}

    /** Create a container that holds each vector middleware fixture with one recorder. */
    public static Container container(MiddlewareRunRecorderFixture recorder) {
        var container = new Container();

        container.setSingleton(FirstMiddlewareFixture.class, new FirstMiddlewareFixture(recorder));
        container.setSingleton(
                SecondMiddlewareFixture.class, new SecondMiddlewareFixture(recorder));
        container.setSingleton(
                ShortCircuitMiddlewareFixture.class, new ShortCircuitMiddlewareFixture(recorder));

        return container;
    }

    /** Get the fixture class of each neutral middleware name, as a class of the given stage. */
    public static <T> List<Class<? extends T>> classes(@Nullable Object names, Class<T> stage) {
        if (!(names instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture("The vector middleware names are not a list");
        }

        List<Class<? extends T>> classes = new ArrayList<>();

        for (Object name : list) {
            if (!(name instanceof String string)) {
                throw new VectorConsumerErrorFixture("The vector middleware name is not a string");
            }

            classes.add(fixtureClass(string).asSubclass(stage));
        }

        return classes;
    }

    /** Get the fixture classes of the neutral middleware names, as an array for a varargs call. */
    @SuppressWarnings("unchecked")
    public static <T> Class<? extends T>[] array(@Nullable Object names, Class<T> stage) {
        return classes(names, stage).toArray((Class<? extends T>[]) new Class<?>[0]);
    }

    /** Narrow the lists of added middleware names to a list. */
    public static List<?> added(@Nullable Object value) {
        if (!(value instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture("The vector added middleware is not a list");
        }

        return list;
    }

    /** Get the neutral name of each middleware class. */
    public static List<String> names(List<? extends Class<?>> classes) {
        return classes.stream().map(Class::getSimpleName).toList();
    }

    private static Class<? extends VectorMiddlewareFixture> fixtureClass(String name) {
        return switch (name) {
            case "FirstMiddlewareFixture" -> FirstMiddlewareFixture.class;
            case "SecondMiddlewareFixture" -> SecondMiddlewareFixture.class;
            case "ShortCircuitMiddlewareFixture" -> ShortCircuitMiddlewareFixture.class;
            default -> throw new VectorConsumerErrorFixture("Unknown vector middleware " + name);
        };
    }
}
