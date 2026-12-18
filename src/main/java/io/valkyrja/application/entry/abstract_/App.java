/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry.abstract_;

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.data.contract.CliGrpcConfigContract;
import io.valkyrja.application.data.contract.CliHttpConfigContract;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.directory.Directory;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.kernel.contract.CliApplicationContract;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.container.data.contract.ContainerDataContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.ServiceProvider;
import io.valkyrja.support.time.Microtime;
import java.util.function.BiFunction;

public abstract class App {

    private static Long APP_START = 0L;

    public static Long getAppStart() {
        return APP_START;
    }

    /**
     * Run the process-wide steps, then boot an application from the given factory.
     *
     * @param config the application config
     * @param factory builds the protocol's application from the container and the config
     * @return the bootstrapped application
     */
    public static <C extends ConfigContract, A extends ApplicationContract> A start(
            C config, BiFunction<ContainerContract, C, A> factory) {
        if (config.debugMode()) {
            defaultExceptionHandler();
        }

        appStart();
        directory(config.dir());

        return app(config, factory);
    }

    public static void appStart() {
        APP_START = Microtime.get();
    }

    public static void directory(String dir) {
        Directory.setBasePath(dir);
    }

    /**
     * Boot an application from the given factory in a new container, with no process-wide step.
     *
     * @param config the application config
     * @param factory builds the protocol's application from the container and the config
     * @return the bootstrapped application
     */
    public static <C extends ConfigContract, A extends ApplicationContract> A app(
            C config, BiFunction<ContainerContract, C, A> factory) {
        ContainerContract container = getContainer();
        A app = factory.apply(container, config);

        bootstrapServices(app, container, config);

        return app;
    }

    public static ContainerContract getContainer() {
        return new Container();
    }

    public static void bootstrapServices(
            ApplicationContract app, ContainerContract container, ConfigContract config) {
        container.setSingleton(ContainerContract.class, container);
        container.setSingleton(ApplicationContract.class, app);

        if (app instanceof CliApplicationContract cliApp) {
            container.setSingleton(CliApplicationContract.class, cliApp);
        }

        if (app instanceof HttpApplicationContract httpApp) {
            container.setSingleton(HttpApplicationContract.class, httpApp);
        }

        if (app instanceof GrpcApplicationContract grpcApp) {
            container.setSingleton(GrpcApplicationContract.class, grpcApp);
        }

        container.setSingleton(ConfigContract.class, config);
        bindConcreteConfig(container, config);

        if (config instanceof CliConfigContract cliConfig) {
            container.setSingleton(CliConfigContract.class, cliConfig);
        }

        if (config instanceof HttpConfigContract httpConfig) {
            container.setSingleton(HttpConfigContract.class, httpConfig);
        }

        if (config instanceof GrpcConfigContract grpcConfig) {
            container.setSingleton(GrpcConfigContract.class, grpcConfig);
        }

        if (config instanceof CliHttpConfigContract cliHttpConfig) {
            container.setSingleton(CliHttpConfigContract.class, cliHttpConfig);
        }

        if (config instanceof CliGrpcConfigContract cliGrpcConfig) {
            container.setSingleton(CliGrpcConfigContract.class, cliGrpcConfig);
        }

        app.publishProviderCallbacks();

        loadContainerData(container);
    }

    /**
     * Bind the config under its own class, so a service can resolve the config record itself.
     *
     * @param container the container
     * @param config the application config
     */
    @SuppressWarnings("unchecked")
    public static void bindConcreteConfig(ContainerContract container, ConfigContract config) {
        container.setSingleton((Class<ConfigContract>) config.getClass(), config);
    }

    public static void loadContainerData(ContainerContract container) {
        if (!container.isSingleton(ContainerDataContract.class)) {
            publishContainerData(container);
        }

        ContainerDataContract containerData = container.getSingleton(ContainerDataContract.class);

        container.setFromData(containerData);
    }

    public static void publishContainerData(ContainerContract container) {
        ServiceProvider.publishData(container);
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
