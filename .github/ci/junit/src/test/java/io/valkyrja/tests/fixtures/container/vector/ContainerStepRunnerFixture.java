/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.container.vector;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/** Runs the steps of a container vector over the containers the steps name. */
public final class ContainerStepRunnerFixture {

    /** The name of the object that a step with no {@code on} runs on. */
    private static final String FIRST = "parent";

    /** The containers of the case, by the name the steps give them. */
    private final Map<String, ContainerContract> containers = new HashMap<>();

    /** The case objects, by label. The first use of a label creates the object. */
    private final Map<String, LabeledObjectFixture> caseObjects = new HashMap<>();

    /** The unprojected result of each top-level step, for {@code same}. */
    private final List<@Nullable Object> results = new ArrayList<>();

    private ContainerStepRunnerFixture() {}

    /**
     * Run the steps of one case, and get the projected result of each step.
     *
     * @param steps The steps of the case
     */
    public static List<@Nullable Object> runSteps(List<Map<String, @Nullable Object>> steps) {
        return new ContainerStepRunnerFixture().run(steps);
    }

    private List<@Nullable Object> run(List<Map<String, @Nullable Object>> steps) {
        // A case that constructs the first object passes its data; every other case starts empty.
        if (steps.isEmpty() || !"construct".equals(steps.get(0).get("call"))) {
            containers.put(FIRST, new Container());
        }

        List<@Nullable Object> projected = new ArrayList<>();
        int last = steps.size() - 1;

        for (int index = 0; index < steps.size(); index++) {
            Map<String, @Nullable Object> step = steps.get(index);
            String call = String.valueOf(step.get("call"));
            @Nullable Object result;

            try {
                result = runStep(containerOf(step), step);
            } catch (RuntimeException exception) {
                // A throws case applies to the last step only, so an earlier throw is a failure of
                // its own.
                if (index == last) {
                    throw exception;
                }

                throw new VectorConsumerErrorFixture(
                        "Step "
                                + index
                                + " `"
                                + call
                                + "` threw "
                                + exception.getClass().getSimpleName()
                                + " before the last step: "
                                + exception.getMessage(),
                        exception);
            }

            results.add(result);
            projected.add(
                    Boolean.TRUE.equals(step.get("catches")) ? result : project(call, result));
        }

        return projected;
    }

    private @Nullable ContainerContract containerOf(Map<String, @Nullable Object> step) {
        Object on = step.get("on");

        return containers.get(on instanceof String name ? name : FIRST);
    }

    /** Run one step, and give the name of the throwable it caught when the step names catches. */
    private @Nullable Object runStep(
            @Nullable ContainerContract container, Map<String, @Nullable Object> step) {
        if (!Boolean.TRUE.equals(step.get("catches"))) {
            return call(container, step);
        }

        try {
            call(container, step);
        } catch (RuntimeException exception) {
            if (exception instanceof VectorConsumerErrorFixture) {
                throw exception;
            }

            return exception.getClass().getSimpleName();
        }

        return null;
    }

    /** Call the container method that the step names. */
    private @Nullable Object call(
            @Nullable ContainerContract container, Map<String, @Nullable Object> step) {
        String call = String.valueOf(step.get("call"));
        List<?> args = step.get("args") instanceof List<?> list ? list : List.of();

        if ("construct".equals(call)) {
            // A construct with no data takes the constructor that has no data argument.
            containers.put(
                    FIRST, args.isEmpty() ? new Container() : new Container(data(mapAt(args, 0))));

            return null;
        }

        if (container == null) {
            throw new VectorConsumerErrorFixture(
                    "Step `" + call + "` names an object that no step created");
        }

        return switch (call) {
            case "createChild" -> createChild(container, stringAt(args, 0), mapAt(args, 1));
            case "same" -> isSameObject(intAt(args, 0), intAt(args, 1));
            case "bind" ->
                    container.bind(
                            idAt(args, 0), factory(stringAt(args, 0), factorySpecAt(args, 1)));
            case "bindSingleton" ->
                    container.bindSingleton(
                            idAt(args, 0), factory(stringAt(args, 0), factorySpecAt(args, 1)));
            case "bindAlias" -> container.bindAlias(idAt(args, 0), idAt(args, 1));
            case "setSingleton" -> setSingleton(container, args);
            case "register" -> register(container, mapAt(args, 0));
            case "setFromData" -> setFromData(container, mapAt(args, 0));
            case "getData" -> container.getData();
            case "has" -> container.has(idAt(args, 0));
            case "isService" -> container.isService(idAt(args, 0));
            case "isSingleton" -> container.isSingleton(idAt(args, 0));
            case "isSingletonBinding" -> container.isSingletonBinding(idAt(args, 0));
            case "isSingletonInstance" -> container.isSingletonInstance(idAt(args, 0));
            case "isAlias" -> container.isAlias(idAt(args, 0));
            case "isDeferred" -> container.isDeferred(idAt(args, 0));
            case "isPublished" -> container.isPublished(idAt(args, 0));
            case "publish" -> publish(container, idAt(args, 0));
            case "get" -> container.get(idAt(args, 0));
            case "getService" -> container.getService(idAt(args, 0), Map.of());
            case "getSingleton" -> container.getSingleton(idAt(args, 0));
            case "getAliased" -> container.getAliased(idAt(args, 0), Map.of());
            case "getAliasedId" -> container.getAliasedId(idAt(args, 0));
            default ->
                    throw new VectorConsumerErrorFixture(
                            "The step call `" + call + "` is not a container vector call");
        };
    }

    /** Report whether two steps returned the same object, as the same call compares them. */
    @SuppressWarnings("ReferenceEquality")
    private boolean isSameObject(int first, int second) {
        return results.get(first) == results.get(second);
    }

    /** Project the result of one call to neutral data. */
    private static @Nullable Object project(String call, @Nullable Object result) {
        return switch (call) {
            case "get", "getService", "getSingleton", "getAliased" -> label(result);
            case "getData" ->
                    result instanceof ContainerDataContract data ? projectData(data) : result;
            case "getAliasedId" ->
                    result instanceof Class<?> type ? ContainerVectorIdFixture.toId(type) : null;
            case "has",
                    "isService",
                    "isSingleton",
                    "isSingletonBinding",
                    "isSingletonInstance",
                    "isAlias",
                    "isDeferred",
                    "isPublished",
                    "same" ->
                    result;
            default -> null;
        };
    }

    /** Give the label of a resolved object, or its simple class name when it carries no label. */
    private static @Nullable Object label(@Nullable Object result) {
        if (result instanceof LabeledObjectFixture labeled) {
            return labeled.getLabel();
        }

        return result == null ? null : result.getClass().getSimpleName();
    }

    /** Project container data to its aliases and the sorted ids of its other parts. */
    private static Map<String, Object> projectData(ContainerDataContract data) {
        Map<String, String> aliases = new LinkedHashMap<>();

        for (Map.Entry<Class<?>, Class<?>> alias : data.aliases().entrySet()) {
            aliases.put(
                    ContainerVectorIdFixture.toId(alias.getKey()),
                    ContainerVectorIdFixture.toId(alias.getValue()));
        }

        return Map.of(
                "aliases", aliases,
                "callbacks", sortedIds(data.callbacks()),
                "services", sortedIds(data.services()),
                "singletons", sortedIds(data.singletons()));
    }

    private static List<String> sortedIds(Map<Class<?>, ?> map) {
        return map.keySet().stream().map(ContainerVectorIdFixture::toId).sorted().toList();
    }

    private @Nullable Object createChild(ContainerContract parent, String name, Map<?, ?> options) {
        ContainerData data;

        if (!(options.get("snapshot") instanceof Boolean snapshotted)) {
            throw new VectorConsumerErrorFixture("A createChild step names no snapshot option");
        }

        if (snapshotted) {
            ContainerDataContract snapshot = parent.getData();
            data =
                    new ContainerData(
                            snapshot.aliases(),
                            snapshot.callbacks(),
                            snapshot.services(),
                            snapshot.singletons());
        } else {
            data = new ContainerData();
        }

        containers.put(name, new ChildContainer(parent, data));

        return null;
    }

    private @Nullable Object setSingleton(ContainerContract container, List<?> args) {
        String id = stringAt(args, 0);
        Object object =
                args.size() > 1 ? caseObject(stringOf(args.get(1))) : new LabeledObjectFixture(id);

        container.setSingleton(ContainerVectorIdFixture.toClass(id), object);

        return null;
    }

    private @Nullable Object register(ContainerContract container, Map<?, ?> spec) {
        Map<Class<?>, @Nullable Consumer<ContainerContract>> publishers = new LinkedHashMap<>();
        if (!(spec.get("publishers") instanceof Map<?, ?> declared)) {
            throw new VectorConsumerErrorFixture("A register step names no publishers");
        }

        for (Map.Entry<?, ?> entry : declared.entrySet()) {
            // A null publisher stays null, which cannot be called.
            publishers.put(
                    ContainerVectorIdFixture.toClass(String.valueOf(entry.getKey())),
                    entry.getValue() == null ? null : publisher(listOf(entry.getValue())));
        }

        container.register(new PublishersProviderFixture(publishers));

        return null;
    }

    private @Nullable Object setFromData(ContainerContract container, Map<?, ?> spec) {
        container.setFromData(data(spec));

        return null;
    }

    private static @Nullable Object publish(ContainerContract container, Class<?> id) {
        container.publish(id);

        return null;
    }

    /** Run nested steps on the container that a factory or a publisher receives. */
    private void runNested(ContainerContract container, List<?> steps) {
        for (Object step : steps) {
            runStep(container, stepOf(step));
        }
    }

    /** Build the factory that a factory spec describes. */
    private BiFunction<ContainerContract, Map<String, Object>, Object> factory(
            String id, Map<?, ?> spec) {
        return (container, arguments) -> {
            if (spec.containsKey("runs")) {
                runNested(container, listOf(spec.get("runs")));
            }

            if (Boolean.TRUE.equals(spec.get("returnsNothing"))) {
                return null;
            }

            if (spec.containsKey("returns")) {
                return caseObject(stringOf(spec.get("returns")));
            }

            return new LabeledObjectFixture(
                    spec.containsKey("builds") ? stringOf(spec.get("builds")) : id);
        };
    }

    /** Build one publish callback that runs the given steps. */
    private Consumer<ContainerContract> publisher(List<?> steps) {
        return container -> runNested(container, steps);
    }

    /**
     * Build the container data that a data spec describes. A part the spec omits keeps the value
     * that the constructor with no arguments gives it.
     */
    private ContainerData data(Map<?, ?> spec) {
        ContainerData defaults = new ContainerData();
        Map<Class<?>, Class<?>> aliases = new HashMap<>(defaults.aliases());
        Map<Class<?>, Consumer<ContainerContract>> callbacks = new HashMap<>(defaults.callbacks());
        Map<Class<?>, BiFunction<ContainerContract, Map<String, Object>, Object>> services =
                new HashMap<>(defaults.services());
        Map<Class<?>, Class<?>> singletons = new HashMap<>(defaults.singletons());

        if (spec.containsKey("aliases")) {
            for (Map.Entry<?, ?> alias : strictMapOf(spec.get("aliases")).entrySet()) {
                aliases.put(
                        ContainerVectorIdFixture.toClass(String.valueOf(alias.getKey())),
                        ContainerVectorIdFixture.toClass(stringOf(alias.getValue())));
            }
        }

        if (spec.containsKey("callbacks")) {
            for (Map.Entry<?, ?> callback : strictMapOf(spec.get("callbacks")).entrySet()) {
                callbacks.put(
                        ContainerVectorIdFixture.toClass(String.valueOf(callback.getKey())),
                        publisher(listOf(callback.getValue())));
            }
        }

        if (spec.containsKey("services")) {
            for (Map.Entry<?, ?> service : strictMapOf(spec.get("services")).entrySet()) {
                String id = String.valueOf(service.getKey());

                services.put(
                        ContainerVectorIdFixture.toClass(id),
                        factory(id, strictMapOf(service.getValue())));
            }
        }

        // The neutral singletons list becomes this port's map of each id to itself.
        if (spec.containsKey("singletons")) {
            for (Object id : listOf(spec.get("singletons"))) {
                Class<?> type = ContainerVectorIdFixture.toClass(stringOf(id));

                singletons.put(type, type);
            }
        }

        return new ContainerData(aliases, callbacks, services, singletons);
    }

    /** Get the case object with a label. The first use of the label creates it. */
    private LabeledObjectFixture caseObject(String label) {
        return caseObjects.computeIfAbsent(label, LabeledObjectFixture::new);
    }

    private static Map<String, @Nullable Object> stepOf(@Nullable Object step) {
        Map<String, @Nullable Object> converted = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : strictMapOf(step).entrySet()) {
            converted.put(String.valueOf(entry.getKey()), entry.getValue());
        }

        return converted;
    }

    private static Map<?, ?> strictMapOf(@Nullable Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }

        throw new VectorConsumerErrorFixture("The vector holds no map where the test reads one");
    }

    private static List<?> listOf(@Nullable Object value) {
        if (value instanceof List<?> list) {
            return list;
        }

        throw new VectorConsumerErrorFixture("The vector holds no list where the test reads one");
    }

    private static String stringOf(@Nullable Object value) {
        if (value instanceof String string) {
            return string;
        }

        throw new VectorConsumerErrorFixture("The vector holds no string where the test reads one");
    }

    private static Map<?, ?> mapAt(List<?> args, int index) {
        if (args.size() > index) {
            return strictMapOf(args.get(index));
        }

        throw new VectorConsumerErrorFixture("The step holds no map argument at " + index);
    }

    /** Get the factory spec of a bind step, which states a default of its own when absent. */
    private static Map<?, ?> factorySpecAt(List<?> args, int index) {
        return args.size() > index ? strictMapOf(args.get(index)) : Map.of();
    }

    private static String stringAt(List<?> args, int index) {
        if (args.size() > index && args.get(index) instanceof String value) {
            return value;
        }

        throw new VectorConsumerErrorFixture("The step holds no string argument at " + index);
    }

    private static int intAt(List<?> args, int index) {
        if (args.size() > index && args.get(index) instanceof Integer value) {
            return value;
        }

        throw new VectorConsumerErrorFixture("The step holds no number argument at " + index);
    }

    private static Class<Object> idAt(List<?> args, int index) {
        return ContainerVectorIdFixture.toClass(stringAt(args, index));
    }
}
