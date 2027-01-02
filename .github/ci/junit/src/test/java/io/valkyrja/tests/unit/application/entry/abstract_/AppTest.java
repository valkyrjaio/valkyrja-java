/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.throwable.exception.ApplicationInvalidTimezoneIdException;
import io.valkyrja.cli.application.data.CliConfig;
import io.valkyrja.cli.application.data.contract.CliConfigContract;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.application.data.GrpcConfig;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.http.application.data.HttpConfig;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.support.time.Microtime;
import io.valkyrja.tests.fixtures.application.entry.AppFixture;
import io.valkyrja.tests.fixtures.application.kernel.ValkyrjaFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link App} application entry point. */
final class AppTest {

    private final App<ApplicationContract> entry = new AppFixture();

    private String originalBasePath;
    private TimeZone originalTimezone;

    /** Build a debug-mode config, overriding only the debug flag. */
    private static Config debugConfig(boolean debugMode) {
        return config(System.getProperty("user.dir"), debugMode);
    }

    private static Config config(String dir, boolean debugMode) {
        return config(dir, debugMode, "UTC");
    }

    private static Config config(String dir, boolean debugMode, String timezone) {
        return new Config(
                "App",
                dir,
                "1.0.0",
                "production",
                debugMode,
                timezone,
                "secret_app_key",
                "app/provider/data",
                "app.provider.data",
                List.of(),
                List.of());
    }

    @BeforeEach
    void captureGlobals() {
        originalBasePath = Directory.basePath(null);
        originalTimezone = TimeZone.getDefault();
    }

    @AfterEach
    void restoreGlobals() {
        Directory.setBasePath(originalBasePath);
        TimeZone.setDefault(originalTimezone);
        Microtime.unfreeze();
    }

    @Test
    void appStartSetsAppStartTime() {
        Microtime.freeze();

        entry.appStart();

        assertEquals(Microtime.get(), App.getAppStart());
    }

    @Test
    void directorySetsBasePath() {
        entry.directory("/app/test/path");

        assertEquals("/app/test/path", Directory.basePath(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"America/Denver", "UTC", "GMT"})
    void startSetsTheDefaultTimezone(String timezone) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));

        entry.start(config("/app/start/path", false, timezone));

        assertEquals(timezone, TimeZone.getDefault().getID());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Not/AZone", ""})
    void startThrowsForATimezoneIdThatDoesNotExist(String timezone) {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));

        var config = config("/app/start/path", false, timezone);

        var exception =
                assertThrows(
                        ApplicationInvalidTimezoneIdException.class, () -> entry.start(config));

        assertEquals("Timezone id `" + timezone + "` does not exist.", exception.getMessage());
        assertEquals("Asia/Tokyo", TimeZone.getDefault().getID());
    }

    @Test
    void appDoesNotSetTheDefaultTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Denver"));

        entry.app(config("/app/start/path", false, "Asia/Tokyo"));

        assertEquals("America/Denver", TimeZone.getDefault().getID());
    }

    @Test
    void getContainerReturnsDistinctContainers() {
        var first = entry.getContainer();
        var second = entry.getContainer();

        assertInstanceOf(Container.class, first);
        assertNotSame(first, second);
    }

    @Test
    void getApplicationReturnsValkyrjaBackedByContainer() {
        var container = new Container();

        var app = entry.getApplication(container, new Config());

        assertInstanceOf(ValkyrjaFixture.class, app);
        assertSame(container, app.getContainer());
    }

    @Test
    void appBindsCoreSingletonsAndContainerData() {
        var config = new Config();

        var app = entry.app(config);
        var container = app.getContainer();

        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
        assertSame(container, container.getSingleton(ContainerContract.class));
        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapServicesBindsNoCliConfig() {
        var container = new Container();
        var config = new CliConfig();
        var app = entry.getApplication(container, config);

        entry.bootstrapServices(app, container, config);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(CliConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsNoHttpConfig() {
        var container = new Container();
        var config = new HttpConfig();
        var app = entry.getApplication(container, config);

        entry.bootstrapServices(app, container, config);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(HttpConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsNoGrpcConfig() {
        var container = new Container();
        var config = new GrpcConfig();
        var app = entry.getApplication(container, config);

        entry.bootstrapServices(app, container, config);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(GrpcConfigContract.class));
    }

    @Test
    void startWithDebugModeEnabled() {
        var app = entry.start(debugConfig(true));

        assertTrue(app.getDebugMode());
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void startCallsTheStepsThatASubclassOverrides() {
        var steps = new ArrayList<String>();
        var container = new Container();
        var overriding =
                new App<ApplicationContract>() {
                    @Override
                    public ApplicationContract getApplication(
                            ContainerContract container, ConfigContract config) {
                        return new ValkyrjaFixture(container, config);
                    }

                    @Override
                    public void defaultExceptionHandler() {
                        steps.add("exception handler");
                    }

                    @Override
                    public void bootstrapTimezone(String timezone) {
                        steps.add(timezone);
                    }

                    @Override
                    public ContainerContract getContainer() {
                        return container;
                    }
                };

        var app = overriding.start(debugConfig(true));

        assertEquals(List.of("exception handler", "UTC"), steps);
        assertSame(container, app.getContainer());
    }

    @Test
    void startWithDebugModeDisabled() {
        var app = entry.start(debugConfig(false));

        assertTrue(App.getAppStart() > 0);
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void loadContainerDataSkipsPublishWhenAlreadyPresent() {
        var app = entry.app(new Config());
        var container = app.getContainer();

        // ContainerData is already bound from the first app() call; this exercises the
        // branch that skips republishing and re-imports the existing snapshot.
        entry.loadContainerData(container);

        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapThrowableHandlerAndDefaultExceptionHandlerAreNoOps() {
        var container = new Container();
        var app = entry.getApplication(container, new Config());

        // No-op hooks — invoked for coverage, must not throw.
        entry.bootstrapThrowableHandler(app, container);
        entry.defaultExceptionHandler();
    }

    @Test
    void abstractClassIsInstantiableBySubclass() {
        var instance = new AppFixture();

        assertInstanceOf(App.class, instance);
    }

    @Test
    void startRecordsTheStartTimeAndSetsTheBasePath() {
        Microtime.freeze();

        entry.start(config("/app/start/path", false));

        assertEquals(Microtime.get(), App.getAppStart());
        assertEquals("/app/start/path", Directory.basePath(null));
    }

    @Test
    void loadContainerDataImportsTheBoundData() {
        var container = new Container();
        container.setSingleton(
                ContainerDataContract.class,
                new ContainerData(
                        Map.of(CharSequence.class, String.class), Map.of(), Map.of(), Map.of()));

        entry.loadContainerData(container);

        assertTrue(container.isAlias(CharSequence.class));
    }
}
