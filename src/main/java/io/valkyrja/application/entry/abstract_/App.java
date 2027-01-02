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
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.throwable.exception.ApplicationInvalidTimezoneIdException;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.ContainerServiceProvider;
import io.valkyrja.support.time.Microtime;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicLong;

public abstract class App<T extends ApplicationContract> {

    private static final AtomicLong APP_START = new AtomicLong();

    public static Long getAppStart() {
        return APP_START.get();
    }

    public T start(ConfigContract config) {
        if (config.debugMode()) {
            defaultExceptionHandler();
        }

        appStart();
        directory(config.dir());
        bootstrapTimezone(config.timezone());

        return app(config);
    }

    public void appStart() {
        APP_START.set(Microtime.get());
    }

    public void directory(String dir) {
        Directory.setBasePath(dir);
    }

    /**
     * Set the default timezone of the process.
     *
     * @param timezone the timezone id
     * @throws ApplicationInvalidTimezoneIdException when the timezone id does not exist
     */
    public void bootstrapTimezone(String timezone) {
        TimeZone zone = TimeZone.getTimeZone(timezone);

        // getTimeZone() returns the zone GMT for an id that it does not know.
        if (zone.getID().equals("GMT") && !timezone.equals("GMT")) {
            throw new ApplicationInvalidTimezoneIdException(timezone);
        }

        TimeZone.setDefault(zone);
    }

    public T app(ConfigContract config) {
        ContainerContract container = getContainer();
        T app = getApplication(container, config);

        bootstrapServices(app, container, config);

        return app;
    }

    public ContainerContract getContainer() {
        return new Container();
    }

    public abstract T getApplication(ContainerContract container, ConfigContract config);

    public void bootstrapServices(T app, ContainerContract container, ConfigContract config) {
        bindConfig(config, container);
        container.setSingleton(ContainerContract.class, container);
        bindApplication(app, container);

        app.publishProviderCallbacks();

        loadContainerData(container);
    }

    /**
     * Bind the config to the container.
     *
     * @param config the application configuration
     * @param container the container
     */
    public void bindConfig(ConfigContract config, ContainerContract container) {
        container.setSingleton(ConfigContract.class, config);

        if (config instanceof CliConfigContract cliConfig) {
            container.setSingleton(CliConfigContract.class, cliConfig);
        }

        if (config instanceof GrpcConfigContract grpcConfig) {
            container.setSingleton(GrpcConfigContract.class, grpcConfig);
        }
    }

    /**
     * Bind the application to the container.
     *
     * @param app the application
     * @param container the container
     */
    public void bindApplication(T app, ContainerContract container) {
        container.setSingleton(ApplicationContract.class, app);
    }

    public void loadContainerData(ContainerContract container) {
        if (!container.isSingleton(ContainerDataContract.class)) {
            publishContainerData(container);
        }

        ContainerDataContract containerData = container.getSingleton(ContainerDataContract.class);

        container.setFromData(containerData);
    }

    public void publishContainerData(ContainerContract container) {
        ContainerServiceProvider.publishData(container);
    }

    /**
     * Bootstrap the throwable handler for the application.
     *
     * <p>Override in subclasses to register a concrete error handler when debug mode is enabled.
     * No-op by default — Java does not ship a universal display-errors handler the way PHP ships
     * Whoops.
     */
    public void bootstrapThrowableHandler(ApplicationContract app, ContainerContract container) {
        // Subclasses may register a debug-mode throwable handler here
    }

    /** Set a default exception handler used before the container-bound one is available. */
    public void defaultExceptionHandler() {}
}
