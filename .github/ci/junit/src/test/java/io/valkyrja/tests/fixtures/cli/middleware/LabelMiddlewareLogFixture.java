/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.cli.middleware;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.tests.fixtures.cli.middleware.abstract_.LabelMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Records the label of each label middleware that runs, and maps a vector label to its class. */
public final class LabelMiddlewareLogFixture {

    private final List<String> labels = new ArrayList<>();

    /** Record that the middleware with the label ran. */
    public void record(String label) {
        labels.add(label);
    }

    /** Get the recorded labels, in the order the middleware ran. */
    public List<String> getLabels() {
        return List.copyOf(labels);
    }

    /** Create a container that resolves each label middleware to an instance that uses this log. */
    public ContainerContract createContainer() {
        Container container = new Container();
        container.setSingleton(
                FirstLabelMiddlewareFixture.class, new FirstLabelMiddlewareFixture(this));
        container.setSingleton(
                SecondLabelMiddlewareFixture.class, new SecondLabelMiddlewareFixture(this));
        container.setSingleton(
                StopLabelMiddlewareFixture.class, new StopLabelMiddlewareFixture(this));

        return container;
    }

    /** Get the middleware class of a vector label. */
    public static Class<? extends LabelMiddlewareFixture> classOf(@Nullable Object label) {
        return switch (String.valueOf(label)) {
            case "first" -> FirstLabelMiddlewareFixture.class;
            case "second" -> SecondLabelMiddlewareFixture.class;
            case "stop" -> StopLabelMiddlewareFixture.class;
            default ->
                    throw new VectorConsumerErrorFixture(
                            "The test has no middleware with the label `" + label + "`");
        };
    }

    /** Get the middleware class of each vector label in a list. */
    public static List<Class<? extends LabelMiddlewareFixture>> classesOf(@Nullable Object labels) {
        List<Class<? extends LabelMiddlewareFixture>> classes = new ArrayList<>();

        if (labels instanceof List<?> list) {
            for (Object label : list) {
                classes.add(classOf(label));
            }
        }

        return classes;
    }

    /** Get the middleware class of each vector label in a list, as an array for a varargs call. */
    @SuppressWarnings("unchecked")
    public static Class<? extends LabelMiddlewareFixture>[] classArrayOf(@Nullable Object labels) {
        return classesOf(labels).toArray(new Class[0]);
    }

    /** Get the vector label of each middleware class. */
    public static List<String> labelsOf(List<? extends Class<?>> classes) {
        List<String> labels = new ArrayList<>();

        for (Class<?> middleware : classes) {
            labels.add(labelOf(middleware));
        }

        return labels;
    }

    /** Get the vector label of a middleware class. */
    private static String labelOf(Class<?> middleware) {
        if (middleware == FirstLabelMiddlewareFixture.class) {
            return "first";
        }

        if (middleware == SecondLabelMiddlewareFixture.class) {
            return "second";
        }

        if (middleware == StopLabelMiddlewareFixture.class) {
            return "stop";
        }

        return middleware.getSimpleName();
    }
}
