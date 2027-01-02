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
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.contract.ListenerProviderContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.List;

public abstract class ChildApplication implements ApplicationContract {

    private final ApplicationContract parent;
    private final ContainerContract container;

    protected ChildApplication(ApplicationContract parent, ContainerContract container) {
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
    public List<CliRouteProviderContract> getCliProviders() {
        return parent.getCliProviders();
    }

    @Override
    public List<HttpRouteProviderContract> getHttpProviders() {
        return parent.getHttpProviders();
    }

    @Override
    public List<GrpcRouteProviderContract> getGrpcProviders() {
        return parent.getGrpcProviders();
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
