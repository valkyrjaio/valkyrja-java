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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import io.valkyrja.application.data.CliConfig;
import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.GrpcConfig;
import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.data.contract.CliGrpcConfigContract;
import io.valkyrja.application.data.contract.CliHttpConfigContract;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.CliValkyrja;
import io.valkyrja.application.kernel.GrpcValkyrja;
import io.valkyrja.application.kernel.HttpValkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.kernel.contract.CliApplicationContract;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.support.time.Microtime;
import io.valkyrja.tests.fixtures.application.kernel.ValkyrjaFixture;
import java.util.List;
import java.util.TimeZone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test the {@link App} application entry point. */
final class AppTest {

    private String originalBasePath;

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
    }

    @AfterEach
    void restoreGlobals() {
        Directory.setBasePath(originalBasePath);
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
    void appBuildsTheApplicationFromTheFactoryInANewContainer() {
        var config = new Config();

        var app = App.app(config, ValkyrjaFixture::new);

        assertInstanceOf(ValkyrjaFixture.class, app);
        assertInstanceOf(Container.class, app.getContainer());
    }

    @Test
    void appBindsCoreSingletonsAndContainerData() {
        var config = new Config();

        var app = App.app(config, ValkyrjaFixture::new);
        var container = app.getContainer();

        assertSame(container, container.getSingleton(ContainerContract.class));
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
        assertSame(config, container.getSingleton(Config.class));
        assertEquals(config.timezone(), TimeZone.getDefault().getID());
        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapServicesBindsNoProtocolContractForASharedApplication() {
        var container = new Container();
        var config = new Config();
        var app = new ValkyrjaFixture(container, config);

        App.bootstrapServices(app, container, config);

        assertFalse(container.isSingleton(CliApplicationContract.class));
        assertFalse(container.isSingleton(HttpApplicationContract.class));
        assertFalse(container.isSingleton(GrpcApplicationContract.class));
        assertFalse(container.isSingleton(CliConfigContract.class));
        assertFalse(container.isSingleton(HttpConfigContract.class));
        assertFalse(container.isSingleton(GrpcConfigContract.class));
        assertFalse(container.isSingleton(CliHttpConfigContract.class));
        assertFalse(container.isSingleton(CliGrpcConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsTheCliConfigsOfOtherProtocols() {
        var container = new Container();
        var config =
                mock(
                        ConfigContract.class,
                        withSettings()
                                .extraInterfaces(
                                        CliHttpConfigContract.class, CliGrpcConfigContract.class));
        when(config.timezone()).thenReturn("UTC");
        var app = new ValkyrjaFixture(container, config);

        App.bootstrapServices(app, container, config);

        assertSame(config, container.getSingleton(CliHttpConfigContract.class));
        assertSame(config, container.getSingleton(CliGrpcConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsCliApplicationAndConfig() {
        var container = new Container();
        var config = new CliConfig();
        var app = new CliValkyrja(container, config);

        App.bootstrapServices(app, container, config);

        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(app, container.getSingleton(CliApplicationContract.class));
        assertSame(config, container.getSingleton(CliConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsHttpApplicationAndConfig() {
        var container = new Container();
        var config = new HttpConfig();
        var app = new HttpValkyrja(container, config);

        App.bootstrapServices(app, container, config);

        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(app, container.getSingleton(HttpApplicationContract.class));
        assertSame(config, container.getSingleton(HttpConfigContract.class));
    }

    @Test
    void bootstrapServicesBindsGrpcApplicationAndConfig() {
        var container = new Container();
        var config = new GrpcConfig();
        var app = new GrpcValkyrja(container, config);

        App.bootstrapServices(app, container, config);

        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(app, container.getSingleton(GrpcApplicationContract.class));
        assertSame(config, container.getSingleton(GrpcConfigContract.class));
    }

    @Test
    void startWithDebugModeEnabled() {
        var app = App.start(debugConfig(true), ValkyrjaFixture::new);

        assertTrue(app.getDebugMode());
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void startWithDebugModeDisabled() {
        var app = App.start(debugConfig(false), ValkyrjaFixture::new);

        assertTrue(App.getAppStart() > 0);
        assertSame(app, app.getContainer().getSingleton(ApplicationContract.class));
    }

    @Test
    void loadContainerDataSkipsPublishWhenAlreadyPresent() {
        var app = App.app(new Config(), ValkyrjaFixture::new);
        var container = app.getContainer();

        // ContainerData is already bound from the first app() call; this exercises the
        // branch that skips republishing and re-imports the existing snapshot.
        App.loadContainerData(container);

        assertTrue(container.isSingleton(ContainerDataContract.class));
    }

    @Test
    void bootstrapThrowableHandlerAndDefaultExceptionHandlerAreNoOps() {
        var container = new Container();
        var app = new ValkyrjaFixture(container, new Config());

        // No-op hooks — invoked for coverage, must not throw.
        App.bootstrapThrowableHandler(app, container);
        App.defaultExceptionHandler();
    }

    @Test
    void abstractClassIsInstantiableBySubclass() {
        var instance = new App() {};

        assertInstanceOf(App.class, instance);
    }
}
