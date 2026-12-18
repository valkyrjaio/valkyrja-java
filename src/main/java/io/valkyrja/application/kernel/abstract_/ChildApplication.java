/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel.abstract_;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.contract.ListenerProviderContract;
import java.util.List;

public abstract class ChildApplication<P extends ApplicationContract>
        implements ApplicationContract {

    protected final P parent;
    protected final ContainerContract container;

    protected ChildApplication(P parent, ContainerContract container) {
        this.parent = parent;
        this.container = container;
    }

    @Override
    public ContainerContract getContainer() {
        return container;
    }

    @Override
    public void publishProviderCallbacks() {
        parent.publishProviderCallbacks();
    }

    @Override
    public List<ComponentProviderContract> getProviders() {
        return parent.getProviders();
    }

    @Override
    public List<ServiceProviderContract> getContainerProviders() {
        return parent.getContainerProviders();
    }

    @Override
    public List<ListenerProviderContract> getEventProviders() {
        return parent.getEventProviders();
    }

    @Override
    public boolean getDebugMode() {
        return parent.getDebugMode();
    }

    @Override
    public String getEnvironment() {
        return parent.getEnvironment();
    }

    @Override
    public String getVersion() {
        return parent.getVersion();
    }
}
