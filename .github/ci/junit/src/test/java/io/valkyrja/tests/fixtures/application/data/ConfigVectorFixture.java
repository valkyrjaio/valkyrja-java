/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.data;

import io.valkyrja.application.constant.ApplicationInfo;
import io.valkyrja.application.data.CliConfig;
import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.GrpcConfig;
import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.tests.fixtures.application.provider.tree.ProviderTreeFixture;
import io.valkyrja.tests.fixtures.cli.middleware.PassThroughMiddlewareFixture;
import io.valkyrja.tests.fixtures.grpc.GreeterControllerFixture;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * Builds the application configs from vector input, and projects a config to neutral data. An empty
 * input calls the no-argument constructor. A record has no named arguments, so a setting that a
 * partial input omits takes the value of the no-argument constructor.
 */
public final class ConfigVectorFixture {

    /** The middleware id that each protocol maps to its own pass-through fixture. */
    private static final String FIRST_MIDDLEWARE = "first-middleware";

    private static final String MIDDLEWARE_SUFFIX = "Middleware";

    private static final List<Class<?>> FIRST_MIDDLEWARE_CLASSES =
            List.of(
                    PassThroughMiddlewareFixture.class,
                    PassThroughHttpMiddlewareFixture.class,
                    GreeterControllerFixture.CaughtMiddleware.class);

    private ConfigVectorFixture() {}

    /** Build a base config. */
    public static Config config(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new Config();
        }

        return config(input, callbacksOf(input, new Config().callbacks()));
    }

    /** Build a base config that holds the given callbacks. */
    public static Config config(
            Map<String, @Nullable Object> input, List<Consumer<ApplicationContract>> callbacks) {
        Config defaults = new Config();

        return new Config(
                string(input, "namespace", defaults.namespace()),
                string(input, "dir", defaults.dir()),
                string(input, "version", defaults.version()),
                string(input, "environment", defaults.environment()),
                bool(input, "debugMode", defaults.debugMode()),
                string(input, "timezone", defaults.timezone()),
                string(input, "key", defaults.key()),
                string(input, "dataPath", defaults.dataPath()),
                string(input, "dataNamespace", defaults.dataNamespace()),
                providersOf(input, defaults.providers()),
                callbacks);
    }

    /** Build a CLI config. */
    public static CliConfig cliConfig(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new CliConfig();
        }

        return cliConfig(input, callbacksOf(input, new CliConfig().callbacks()));
    }

    /** Build a CLI config that holds the given callbacks. */
    public static CliConfig cliConfig(
            Map<String, @Nullable Object> input, List<Consumer<ApplicationContract>> callbacks) {
        CliConfig defaults = new CliConfig();
        Class<?> first = PassThroughMiddlewareFixture.class;

        return new CliConfig(
                string(input, "namespace", defaults.namespace()),
                string(input, "dir", defaults.dir()),
                string(input, "version", defaults.version()),
                string(input, "environment", defaults.environment()),
                bool(input, "debugMode", defaults.debugMode()),
                string(input, "timezone", defaults.timezone()),
                string(input, "key", defaults.key()),
                string(input, "dataPath", defaults.dataPath()),
                string(input, "dataNamespace", defaults.dataNamespace()),
                string(input, "applicationName", defaults.applicationName()),
                string(input, "defaultCommandName", defaults.defaultCommandName()),
                middleware(
                        input,
                        "inputReceivedMiddleware",
                        defaults.inputReceivedMiddleware(),
                        first),
                middleware(
                        input, "routeMatchedMiddleware", defaults.routeMatchedMiddleware(), first),
                middleware(
                        input,
                        "routeNotMatchedMiddleware",
                        defaults.routeNotMatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "routeDispatchedMiddleware",
                        defaults.routeDispatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "throwableCaughtMiddleware",
                        defaults.throwableCaughtMiddleware(),
                        first),
                middleware(
                        input,
                        "processExitingMiddleware",
                        defaults.processExitingMiddleware(),
                        first),
                providersOf(input, defaults.providers()),
                callbacks);
    }

    /** Build an HTTP config. */
    public static HttpConfig httpConfig(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new HttpConfig();
        }

        return httpConfig(input, callbacksOf(input, new HttpConfig().callbacks()));
    }

    /** Build an HTTP config that holds the given callbacks. */
    public static HttpConfig httpConfig(
            Map<String, @Nullable Object> input, List<Consumer<ApplicationContract>> callbacks) {
        HttpConfig defaults = new HttpConfig();
        Class<?> first = PassThroughHttpMiddlewareFixture.class;

        return new HttpConfig(
                string(input, "namespace", defaults.namespace()),
                string(input, "dir", defaults.dir()),
                string(input, "version", defaults.version()),
                string(input, "environment", defaults.environment()),
                bool(input, "debugMode", defaults.debugMode()),
                string(input, "timezone", defaults.timezone()),
                string(input, "key", defaults.key()),
                string(input, "dataPath", defaults.dataPath()),
                string(input, "dataNamespace", defaults.dataNamespace()),
                defaults.port(),
                providersOf(input, defaults.providers()),
                callbacks,
                middleware(
                        input,
                        "requestReceivedMiddleware",
                        defaults.requestReceivedMiddleware(),
                        first),
                middleware(
                        input, "routeMatchedMiddleware", defaults.routeMatchedMiddleware(), first),
                middleware(
                        input,
                        "routeNotMatchedMiddleware",
                        defaults.routeNotMatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "routeDispatchedMiddleware",
                        defaults.routeDispatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "throwableCaughtMiddleware",
                        defaults.throwableCaughtMiddleware(),
                        first),
                middleware(
                        input,
                        "sendingResponseMiddleware",
                        defaults.sendingResponseMiddleware(),
                        first),
                middleware(
                        input, "responseSentMiddleware", defaults.responseSentMiddleware(), first));
    }

    /** Build a gRPC config. */
    public static GrpcConfig grpcConfig(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new GrpcConfig();
        }

        return grpcConfig(input, callbacksOf(input, new GrpcConfig().callbacks()));
    }

    /** Build a gRPC config that holds the given callbacks. */
    public static GrpcConfig grpcConfig(
            Map<String, @Nullable Object> input, List<Consumer<ApplicationContract>> callbacks) {
        GrpcConfig defaults = new GrpcConfig();
        Class<?> first = GreeterControllerFixture.CaughtMiddleware.class;

        return new GrpcConfig(
                string(input, "namespace", defaults.namespace()),
                string(input, "dir", defaults.dir()),
                string(input, "version", defaults.version()),
                string(input, "environment", defaults.environment()),
                bool(input, "debugMode", defaults.debugMode()),
                string(input, "timezone", defaults.timezone()),
                string(input, "key", defaults.key()),
                string(input, "dataPath", defaults.dataPath()),
                string(input, "dataNamespace", defaults.dataNamespace()),
                defaults.port(),
                input.containsKey("maxInboundMessages")
                        ? require(
                                input.get("maxInboundMessages"),
                                Integer.class,
                                "maxInboundMessages")
                        : defaults.maxInboundMessages(),
                providersOf(input, defaults.providers()),
                callbacks,
                middleware(
                        input, "callReceivedMiddleware", defaults.callReceivedMiddleware(), first),
                middleware(
                        input, "routeMatchedMiddleware", defaults.routeMatchedMiddleware(), first),
                middleware(
                        input,
                        "routeNotMatchedMiddleware",
                        defaults.routeNotMatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "routeDispatchedMiddleware",
                        defaults.routeDispatchedMiddleware(),
                        first),
                middleware(
                        input,
                        "throwableCaughtMiddleware",
                        defaults.throwableCaughtMiddleware(),
                        first),
                middleware(
                        input,
                        "sendingResponseMiddleware",
                        defaults.sendingResponseMiddleware(),
                        first),
                middleware(
                        input, "responseSentMiddleware", defaults.responseSentMiddleware(), first));
    }

    /** Project the base settings of a config. */
    public static Map<String, @Nullable Object> project(ConfigContract config) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();

        result.put("namespace", config.namespace());
        result.put("dir", config.dir());
        result.put("version", config.version());
        result.put("versionIsFrameworkVersion", ApplicationInfo.VERSION.equals(config.version()));
        result.put("environment", config.environment());
        result.put("debugMode", config.debugMode());
        result.put("timezone", config.timezone());
        result.put("key", config.key());
        result.put("keyIsSet", !config.key().isEmpty());
        result.put("dataPath", config.dataPath());
        result.put("dataNamespace", config.dataNamespace());
        result.put("providers", ProviderTreeFixture.idsOf(config.providers()));
        result.put("callbacks", config.callbacks().size());

        return result;
    }

    /** Project a CLI config. */
    public static Map<String, @Nullable Object> project(CliConfig config) {
        Map<String, @Nullable Object> result = project((ConfigContract) config);

        result.put("applicationName", config.applicationName());
        result.put("defaultCommandName", config.defaultCommandName());
        result.put("inputReceivedMiddleware", idsOf(config.inputReceivedMiddleware()));
        result.put("routeMatchedMiddleware", idsOf(config.routeMatchedMiddleware()));
        result.put("routeNotMatchedMiddleware", idsOf(config.routeNotMatchedMiddleware()));
        result.put("routeDispatchedMiddleware", idsOf(config.routeDispatchedMiddleware()));
        result.put("throwableCaughtMiddleware", idsOf(config.throwableCaughtMiddleware()));
        result.put("processExitingMiddleware", idsOf(config.processExitingMiddleware()));

        return result;
    }

    /** Project an HTTP config. */
    public static Map<String, @Nullable Object> project(HttpConfig config) {
        Map<String, @Nullable Object> result = project((ConfigContract) config);

        result.put("requestReceivedMiddleware", idsOf(config.requestReceivedMiddleware()));
        result.put("routeMatchedMiddleware", idsOf(config.routeMatchedMiddleware()));
        result.put("routeNotMatchedMiddleware", idsOf(config.routeNotMatchedMiddleware()));
        result.put("routeDispatchedMiddleware", idsOf(config.routeDispatchedMiddleware()));
        result.put("throwableCaughtMiddleware", idsOf(config.throwableCaughtMiddleware()));
        result.put("sendingResponseMiddleware", idsOf(config.sendingResponseMiddleware()));
        result.put("responseSentMiddleware", idsOf(config.responseSentMiddleware()));

        return result;
    }

    /** Project a gRPC config. */
    public static Map<String, @Nullable Object> project(GrpcConfig config) {
        Map<String, @Nullable Object> result = project((ConfigContract) config);

        result.put("maxInboundMessages", config.maxInboundMessages());
        result.put("callReceivedMiddleware", idsOf(config.callReceivedMiddleware()));
        result.put("routeMatchedMiddleware", idsOf(config.routeMatchedMiddleware()));
        result.put("routeNotMatchedMiddleware", idsOf(config.routeNotMatchedMiddleware()));
        result.put("routeDispatchedMiddleware", idsOf(config.routeDispatchedMiddleware()));
        result.put("throwableCaughtMiddleware", idsOf(config.throwableCaughtMiddleware()));
        result.put("sendingResponseMiddleware", idsOf(config.sendingResponseMiddleware()));
        result.put("responseSentMiddleware", idsOf(config.responseSentMiddleware()));

        return result;
    }

    /** Get the neutral id of each middleware class: kebab case without the Middleware suffix. */
    public static List<String> idsOf(List<? extends Class<?>> middleware) {
        List<String> ids = new ArrayList<>();

        for (Class<?> type : middleware) {
            if (FIRST_MIDDLEWARE_CLASSES.contains(type)) {
                ids.add(FIRST_MIDDLEWARE);

                continue;
            }

            String name = type.getSimpleName();

            if (name.endsWith(MIDDLEWARE_SUFFIX)) {
                name = name.substring(0, name.length() - MIDDLEWARE_SUFFIX.length());
            }

            ids.add(ProviderTreeFixture.kebab(name));
        }

        return ids;
    }

    private static String string(Map<String, @Nullable Object> input, String key, String fallback) {
        return input.containsKey(key) ? require(input.get(key), String.class, key) : fallback;
    }

    private static boolean bool(Map<String, @Nullable Object> input, String key, boolean fallback) {
        return input.containsKey(key) ? require(input.get(key), Boolean.class, key) : fallback;
    }

    private static <T> T require(@Nullable Object value, Class<T> type, String key) {
        if (!type.isInstance(value)) {
            throw new VectorConsumerErrorFixture(
                    "The input `" + key + "` is not a " + type.getSimpleName());
        }

        return type.cast(value);
    }

    private static List<ComponentProviderContract> providersOf(
            Map<String, @Nullable Object> input, List<ComponentProviderContract> fallback) {
        return input.containsKey("providers") ? ProviderTreeFixture.providersOf(input) : fallback;
    }

    private static List<Consumer<ApplicationContract>> callbacksOf(
            Map<String, @Nullable Object> input, List<Consumer<ApplicationContract>> fallback) {
        if (!input.containsKey("callbacks")) {
            return fallback;
        }

        Consumer<ApplicationContract> callback = app -> {};

        return Collections.nCopies(
                require(input.get("callbacks"), Integer.class, "callbacks"), callback);
    }

    private static <T> List<Class<? extends T>> middleware(
            Map<String, @Nullable Object> input,
            String key,
            List<Class<? extends T>> fallback,
            Class<?> first) {
        if (!input.containsKey(key)) {
            return fallback;
        }

        List<?> ids = require(input.get(key), List.class, key);

        List<Class<? extends T>> classes = new ArrayList<>();

        for (Object id : ids) {
            if (!FIRST_MIDDLEWARE.equals(id)) {
                throw new VectorConsumerErrorFixture(
                        "No middleware fixture has the id `" + id + "`");
            }

            @SuppressWarnings("unchecked")
            Class<? extends T> type = (Class<? extends T>) first;

            classes.add(type);
        }

        return classes;
    }
}
