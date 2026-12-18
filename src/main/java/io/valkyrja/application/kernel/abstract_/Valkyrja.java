/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel.abstract_;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.contract.ListenerProviderContract;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public abstract class Valkyrja implements ApplicationContract {

    protected final ContainerContract container;
    protected final ConfigContract config;

    protected List<ComponentProviderContract> providers = List.of();
    protected List<ServiceProviderContract> serviceProviders = List.of();
    protected List<ListenerProviderContract> eventProviders = List.of();

    protected Valkyrja(ContainerContract container, ConfigContract config) {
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

        providers = new ArrayList<>();

        for (ComponentProviderContract provider : config.providers()) {
            collectProviders(provider);
        }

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

    protected void collectProviders(ComponentProviderContract provider) {
        for (ComponentProviderContract nested : provider.getComponentProviders(this)) {
            collectProviders(nested);
        }
        providers.add(provider);
    }

    protected void bootstrapTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(config.timezone()));
    }
}
