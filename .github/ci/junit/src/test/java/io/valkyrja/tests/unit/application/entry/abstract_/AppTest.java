/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.application.data.CliConfig;
import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.Valkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.support.time.Microtime;
import io.valkyrja.tests.fixtures.application.data.ConfigVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import io.valkyrja.throwable.handler.contract.ThrowableHandlerContract;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link App} application entry point. */
final class AppTest {

    private String originalBasePath;

    private TimeZone originalTimeZone;

    /** Build a debug-mode config, overriding only the debug flag. */
    private static Config debugConfig(boolean debugMode) {
        return new Config(
                "App",
                System.getProperty("user.dir"),
                "1.0.0",
                "production",
                debugMode,
                "UTC",
                "secret_app_key",
                "app/provider/data",
                "app.provider.data",
                List.of(),
                List.of());
    }

    @BeforeEach
    void captureGlobals() {
        originalBasePath = Directory.basePath(null);
        originalTimeZone = TimeZone.getDefault();
    }

    @AfterEach
    void restoreGlobals() {
        Directory.setBasePath(originalBasePath);
        TimeZone.setDefault(originalTimeZone);
        Microtime.unfreeze();
    }

    @Test
    void appStartSetsAppStartTime() {
        Microtime.freeze();

        App.appStart();

        assertEquals(Microtime.get(), App.getAppStart());
    }

    @Test
    void directorySetsBasePath() {
        App.directory("/app/test/path");

        assertEquals("/app/test/path", Directory.basePath(null));
    }

    @Test
    void getContainerReturnsDistinctContainers() {
        var first = App.getContainer();
        var second = App.getContainer();

        assertInstanceOf(Container.class, first);
        assertNotSame(first, second);
    }

    @Test
    void getApplicationReturnsValkyrjaBackedByContainer() {
        var container = new Container();

        var app = App.getApplication(container, new Config());

        assertInstanceOf(Valkyrja.class, app);
        assertSame(container, app.getContainer());
    }

    @Test
    void appBindsCoreSingletonsAndContainerData() {
        var config = new Config();

        var app = App.app(config);
        var container = app.getContainer();

        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
        assertEquals(config.timezone(), TimeZone.getDefault().getID());
        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapServicesBindsCliConfig() {
        var container = new Container();
        var config = new CliConfig();
        var app = App.getApplication(container, config);

        App.bootstrapServices(app, container, config);

        assertTrue(container.isSingleton(CliConfigContract.class));
        assertSame(config, container.getSingleton(CliConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsHttpConfig() {
        var container = new Container();
        var config = new HttpConfig();
        var app = App.getApplication(container, config);

        App.bootstrapServices(app, container, config);

        assertTrue(container.isSingleton(HttpConfigContract.class));
        assertSame(config, container.getSingleton(HttpConfigContract.class));
    }

    @Test
    void startWithDebugModeEnabled() {
        var app = App.start(debugConfig(true));

        assertTrue(app.getDebugMode());
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void startWithDebugModeDisabled() {
        var app = App.start(debugConfig(false));

        assertTrue(App.getAppStart() > 0);
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void loadContainerDataSkipsPublishWhenAlreadyPresent() {
        var app = App.app(new Config());
        var container = app.getContainer();

        // ContainerData is already bound from the first app() call; this exercises the
        // branch that skips republishing and re-imports the existing snapshot.
        App.loadContainerData(container);

        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapThrowableHandlerAndDefaultExceptionHandlerAreNoOps() {
        var container = new Container();
        var app = App.getApplication(container, new Config());

        // No-op hooks — invoked for coverage, must not throw.
        App.bootstrapThrowableHandler(app, container);
        App.defaultExceptionHandler();
    }

    @Test
    void abstractClassIsInstantiableBySubclass() {
        var instance = new App() {};

        assertInstanceOf(App.class, instance);
    }

    /** Report whether a container resolves an id to the given object. */
    private static boolean bindsVectorObject(
            ContainerContract container, Class<?> id, @Nullable Object object) {
        return object != null && container.has(id) && container.get(id) == object;
    }

    /** Get the config arguments of a vector input. An input with no arguments has none. */
    private static Map<String, @Nullable Object> argumentsOf(Map<String, @Nullable Object> input) {
        Object arguments = input.get("args");

        if (arguments == null) {
            return Map.of();
        }

        if (!(arguments instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture("The input `args` is not a map");
        }

        Map<String, @Nullable Object> result = new LinkedHashMap<>();

        map.forEach((key, value) -> result.put(String.valueOf(key), value));

        return result;
    }

    static Stream<Named<VectorCaseFixture>> provideStartVectors() {
        return VectorLoaderFixture.provide("application.entry.abstract.app.start");
    }

    @ParameterizedTest
    @MethodSource("provideStartVectors")
    void startVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> vectorInput = vectorCase.inputMap();
                    Map<String, @Nullable Object> arguments = argumentsOf(vectorInput);
                    AtomicInteger calls = new AtomicInteger();
                    AtomicReference<@Nullable ContainerDataContract> published =
                            new AtomicReference<>();
                    List<Consumer<ApplicationContract>> callbacks = new ArrayList<>();

                    if (vectorInput.containsKey("callbacks")) {
                        if (!(vectorInput.get("callbacks") instanceof List<?> names)) {
                            throw new VectorConsumerErrorFixture(
                                    "The input `callbacks` is not a list");
                        }

                        for (Object name : names) {
                            callbacks.add(
                                    switch (String.valueOf(name)) {
                                        case "record" -> app -> calls.incrementAndGet();
                                        case "publish-container-data" ->
                                                app -> {
                                                    ContainerDataContract data =
                                                            app.getContainer().getData();

                                                    app.getContainer()
                                                            .setSingleton(
                                                                    ContainerDataContract.class,
                                                                    data);
                                                    published.set(data);
                                                };
                                        default ->
                                                throw new VectorConsumerErrorFixture(
                                                        "No callback has the id `" + name + "`");
                                    });
                        }
                    }

                    boolean withCallbacks = vectorInput.containsKey("callbacks");
                    ConfigContract config =
                            switch (String.valueOf(vectorInput.get("config"))) {
                                case "config" ->
                                        withCallbacks
                                                ? ConfigVectorFixture.config(arguments, callbacks)
                                                : ConfigVectorFixture.config(arguments);
                                case "http-config" ->
                                        withCallbacks
                                                ? ConfigVectorFixture.httpConfig(
                                                        arguments, callbacks)
                                                : ConfigVectorFixture.httpConfig(arguments);
                                case "cli-config" ->
                                        withCallbacks
                                                ? ConfigVectorFixture.cliConfig(
                                                        arguments, callbacks)
                                                : ConfigVectorFixture.cliConfig(arguments);
                                case "grpc-config" ->
                                        withCallbacks
                                                ? ConfigVectorFixture.grpcConfig(
                                                        arguments, callbacks)
                                                : ConfigVectorFixture.grpcConfig(arguments);
                                default ->
                                        throw new VectorConsumerErrorFixture(
                                                "No config class has the id `"
                                                        + vectorInput.get("config")
                                                        + "`");
                            };

                    ApplicationContract application = App.start(config);
                    ContainerContract container = application.getContainer();
                    Map<String, @Nullable Object> result = new LinkedHashMap<>();

                    result.put(
                            "configContract",
                            bindsVectorObject(container, ConfigContract.class, config));
                    result.put(
                            "configClass", bindsVectorObject(container, config.getClass(), config));
                    result.put(
                            "containerContract",
                            bindsVectorObject(container, ContainerContract.class, container));
                    result.put(
                            "applicationContract",
                            bindsVectorObject(container, ApplicationContract.class, application));
                    result.put(
                            "httpConfigContract",
                            bindsVectorObject(container, HttpConfigContract.class, config));
                    result.put(
                            "cliConfigContract",
                            bindsVectorObject(container, CliConfigContract.class, config));
                    result.put(
                            "grpcConfigContract",
                            bindsVectorObject(container, GrpcConfigContract.class, config));
                    result.put("basePath", Directory.basePath(null));
                    result.put("defaultTimezone", TimeZone.getDefault().getID());
                    result.put("callbackCalls", calls.get());
                    result.put(
                            "containerDataFromCallback",
                            bindsVectorObject(
                                    container, ContainerDataContract.class, published.get()));

                    return result;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideBootstrapThrowableHandlerVectors() {
        return VectorLoaderFixture.provide(
                "application.entry.abstract.app.bootstrap-throwable-handler");
    }

    @ParameterizedTest
    @MethodSource("provideBootstrapThrowableHandlerVectors")
    void bootstrapThrowableHandlerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var container = new Container();
                    var application =
                            new Valkyrja(
                                    container, ConfigVectorFixture.config(vectorCase.inputMap()));

                    App.bootstrapThrowableHandler(application, container);

                    return Map.of(
                            "throwableHandlerBound", container.has(ThrowableHandlerContract.class));
                });
    }
}
