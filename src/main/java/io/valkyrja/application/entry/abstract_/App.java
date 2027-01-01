/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry.abstract_;

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.kernel.Valkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.throwable.exception.ApplicationInvalidTimezoneIdException;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.ContainerServiceProvider;
import io.valkyrja.support.time.Microtime;
import java.util.TimeZone;

public abstract class App {

    private static Long APP_START = 0L;

    public static Long getAppStart() {
        return APP_START;
    }

    public static ApplicationContract start(ConfigContract config) {
        if (config.debugMode()) {
            defaultExceptionHandler();
        }

        appStart();
        directory(config.dir());
        bootstrapTimezone(config.timezone());

        return app(config);
    }

    public static void appStart() {
        APP_START = Microtime.get();
    }

    public static void directory(String dir) {
        Directory.setBasePath(dir);
    }

    /**
     * Set the default timezone of the process.
     *
     * @param timezone the timezone id
     * @throws ApplicationInvalidTimezoneIdException when the timezone id does not exist
     */
    public static void bootstrapTimezone(String timezone) {
        TimeZone zone = TimeZone.getTimeZone(timezone);

        // getTimeZone() returns the zone GMT for an id that it does not know.
        if (zone.getID().equals("GMT") && !timezone.equals("GMT")) {
            throw new ApplicationInvalidTimezoneIdException(timezone);
        }

        TimeZone.setDefault(zone);
    }

    public static ApplicationContract app(ConfigContract config) {
        ContainerContract container = getContainer();
        ApplicationContract app = getApplication(container, config);

        bootstrapServices(app, container, config);

        return app;
    }

    public static ContainerContract getContainer() {
        return new Container();
    }

    public static ApplicationContract getApplication(
            ContainerContract container, ConfigContract config) {
        return new Valkyrja(container, config);
    }

    public static void bootstrapServices(
            ApplicationContract app, ContainerContract container, ConfigContract config) {
        container.setSingleton(ApplicationContract.class, app);
        container.setSingleton(ConfigContract.class, config);

        if (config instanceof CliConfigContract cliConfig) {
            container.setSingleton(CliConfigContract.class, cliConfig);
        }

        if (config instanceof HttpConfigContract httpConfig) {
            container.setSingleton(HttpConfigContract.class, httpConfig);
        }

        if (config instanceof GrpcConfigContract grpcConfig) {
            container.setSingleton(GrpcConfigContract.class, grpcConfig);
        }

        app.publishProviderCallbacks();

        loadContainerData(container);
    }

    public static void loadContainerData(ContainerContract container) {
        if (!container.isSingleton(ContainerDataContract.class)) {
            publishContainerData(container);
        }

        ContainerDataContract containerData = container.getSingleton(ContainerDataContract.class);

        container.setFromData(containerData);
    }

    public static void publishContainerData(ContainerContract container) {
        ContainerServiceProvider.publishData(container);
    }

    /**
     * Bootstrap the throwable handler for the application.
     *
     * <p>Override in subclasses to register a concrete error handler when debug mode is enabled.
     * No-op by default — Java does not ship a universal display-errors handler the way PHP ships
     * Whoops.
     */
    public static void bootstrapThrowableHandler(
            ApplicationContract app, ContainerContract container) {
        // Subclasses may register a debug-mode throwable handler here
    }

    /** Set a default exception handler used before the container-bound one is available. */
    public static void defaultExceptionHandler() {}
}
