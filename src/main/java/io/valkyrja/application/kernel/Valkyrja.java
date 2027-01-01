/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.application.throwable.exception.ApplicationProviderCycleException;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.contract.ListenerProviderContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

public class Valkyrja implements ApplicationContract {

    protected final ContainerContract container;
    protected final ConfigContract config;

    protected List<ComponentProviderContract> providers = List.of();
    protected List<ServiceProviderContract> serviceProviders = List.of();
    protected List<ListenerProviderContract> eventProviders = List.of();
    protected List<CliRouteProviderContract> cliRouteProviders = List.of();
    protected List<HttpRouteProviderContract> httpRouteProviders = List.of();
    protected List<GrpcRouteProviderContract> grpcRouteProviders = List.of();

    public Valkyrja(ContainerContract container, ConfigContract config) {
        this.container = container;
        this.config = config;
        bootstrapTimezone();
    }

    @Override
    public ContainerContract getContainer() {
        return container;
    }

    @Override
    public void publishProviderCallbacks() {
        for (var callback : config.callbacks()) {
            callback.accept(this);
        }
    }

    @Override
    public List<ComponentProviderContract> getProviders() {
        if (!providers.isEmpty()) {
            return providers;
        }

        // Requests share one kernel, so each walk fills its own list. A failed walk then caches
        // none.
        List<ComponentProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : config.providers()) {
            collectProviders(provider, collected, new LinkedHashSet<>());
        }

        providers = collected;

        return providers;
    }

    @Override
    public List<ServiceProviderContract> getContainerProviders() {
        if (!serviceProviders.isEmpty()) {
            return serviceProviders;
        }

        serviceProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            serviceProviders.addAll(provider.getContainerProviders(this));
        }

        return serviceProviders;
    }

    @Override
    public List<ListenerProviderContract> getEventProviders() {
        if (!eventProviders.isEmpty()) {
            return eventProviders;
        }

        eventProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            eventProviders.addAll(provider.getEventProviders(this));
        }

        return eventProviders;
    }

    @Override
    public List<CliRouteProviderContract> getCliProviders() {
        if (!cliRouteProviders.isEmpty()) {
            return cliRouteProviders;
        }

        cliRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            cliRouteProviders.addAll(provider.getCliProviders(this));
        }

        return cliRouteProviders;
    }

    @Override
    public List<HttpRouteProviderContract> getHttpProviders() {
        if (!httpRouteProviders.isEmpty()) {
            return httpRouteProviders;
        }

        httpRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            httpRouteProviders.addAll(provider.getHttpProviders(this));
        }

        return httpRouteProviders;
    }

    @Override
    public List<GrpcRouteProviderContract> getGrpcProviders() {
        if (!grpcRouteProviders.isEmpty()) {
            return grpcRouteProviders;
        }

        grpcRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            grpcRouteProviders.addAll(provider.getGrpcProviders(this));
        }

        return grpcRouteProviders;
    }

    @Override
    public boolean getDebugMode() {
        return config.debugMode();
    }

    @Override
    public String getEnvironment() {
        return config.environment();
    }

    @Override
    public String getVersion() {
        return config.version();
    }

    /**
     * Collect the providers that a provider names, and then the provider.
     *
     * @param provider the provider to walk
     * @param collected the list that the walk fills
     * @param path the classes of the providers from the config to the provider
     */
    protected void collectProviders(
            ComponentProviderContract provider,
            List<ComponentProviderContract> collected,
            Set<Class<?>> path) {
        // A provider list constructs new instances each time it runs, so the path compares classes.
        Class<?> providerClass = provider.getClass();

        if (!path.add(providerClass)) {
            throw new ApplicationProviderCycleException(
                    providerClass.getName(), path.stream().map(Class::getName).toList());
        }

        for (ComponentProviderContract nested : provider.getComponentProviders(this)) {
            collectProviders(nested, collected, path);
        }

        path.remove(providerClass);
        collected.add(provider);
    }

    protected void bootstrapTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(config.timezone()));
    }
}
