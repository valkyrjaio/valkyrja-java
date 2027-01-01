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

    // The classes of the providers from the config to the provider that the walk reads.
    protected final Set<Class<?>> providerPath = new LinkedHashSet<>();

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

    // Requests share one kernel, so each getter holds the lock while it fills its list.

    @Override
    public synchronized List<ComponentProviderContract> getProviders() {
        if (!providers.isEmpty()) {
            return providers;
        }

        providers = new ArrayList<>();
        boolean complete = false;

        try {
            for (ComponentProviderContract provider : config.providers()) {
                collectProviders(provider);
            }

            complete = true;
        } finally {
            // A failed walk caches no partial list, so the next call walks again.
            if (!complete) {
                providers = List.of();
            }
        }

        return providers;
    }

    @Override
    public synchronized List<ServiceProviderContract> getContainerProviders() {
        if (!serviceProviders.isEmpty()) {
            return serviceProviders;
        }

        List<ServiceProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            collected.addAll(provider.getContainerProviders(this));
        }

        serviceProviders = collected;

        return serviceProviders;
    }

    @Override
    public synchronized List<ListenerProviderContract> getEventProviders() {
        if (!eventProviders.isEmpty()) {
            return eventProviders;
        }

        List<ListenerProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            collected.addAll(provider.getEventProviders(this));
        }

        eventProviders = collected;

        return eventProviders;
    }

    @Override
    public synchronized List<CliRouteProviderContract> getCliProviders() {
        if (!cliRouteProviders.isEmpty()) {
            return cliRouteProviders;
        }

        List<CliRouteProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            collected.addAll(provider.getCliProviders(this));
        }

        cliRouteProviders = collected;

        return cliRouteProviders;
    }

    @Override
    public synchronized List<HttpRouteProviderContract> getHttpProviders() {
        if (!httpRouteProviders.isEmpty()) {
            return httpRouteProviders;
        }

        List<HttpRouteProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            collected.addAll(provider.getHttpProviders(this));
        }

        httpRouteProviders = collected;

        return httpRouteProviders;
    }

    @Override
    public synchronized List<GrpcRouteProviderContract> getGrpcProviders() {
        if (!grpcRouteProviders.isEmpty()) {
            return grpcRouteProviders;
        }

        List<GrpcRouteProviderContract> collected = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            collected.addAll(provider.getGrpcProviders(this));
        }

        grpcRouteProviders = collected;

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

    protected synchronized void collectProviders(ComponentProviderContract provider) {
        // A provider list constructs new instances each time it runs, so the path compares classes.
        Class<?> providerClass = provider.getClass();

        if (!providerPath.add(providerClass)) {
            throw new ApplicationProviderCycleException(
                    getProviderName(providerClass),
                    providerPath.stream().map(this::getProviderName).toList());
        }

        try {
            for (ComponentProviderContract nested : provider.getComponentProviders(this)) {
                collectProviders(nested);
            }
        } finally {
            providerPath.remove(providerClass);
        }

        providers.add(provider);
    }

    /**
     * Get the class name of a provider without its package.
     *
     * @param providerClass the class of the provider
     * @return the class name
     */
    protected String getProviderName(Class<?> providerClass) {
        // The simple name of an anonymous class is empty.
        String name = providerClass.getName();

        return name.substring(name.lastIndexOf('.') + 1);
    }

    protected void bootstrapTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(config.timezone()));
    }
}
