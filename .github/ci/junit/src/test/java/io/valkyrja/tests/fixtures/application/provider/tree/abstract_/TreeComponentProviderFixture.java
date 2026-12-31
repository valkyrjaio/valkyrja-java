/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.provider.tree.abstract_;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.contract.ListenerProviderContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import io.valkyrja.tests.fixtures.application.provider.tree.ProviderTreeFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.TreeCliRouteProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.TreeGrpcRouteProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.TreeHttpRouteProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.TreeListenerProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.TreeServiceProviderFixture;
import java.util.List;

/**
 * A component provider of the vector provider tree, which reads each of its lists from the tree.
 */
public abstract class TreeComponentProviderFixture implements ComponentProviderContract {

    private final String id;

    private final ProviderTreeFixture tree;

    protected TreeComponentProviderFixture(String id, ProviderTreeFixture tree) {
        this.id = id;
        this.tree = tree;
    }

    /** Get the tree id of this provider. */
    public String id() {
        return id;
    }

    @Override
    public List<ComponentProviderContract> getComponentProviders(ApplicationContract app) {
        return tree.providers(tree.list(id, "components"));
    }

    @Override
    public List<ServiceProviderContract> getContainerProviders(ApplicationContract app) {
        return tree.list(id, "container").stream()
                .<ServiceProviderContract>map(TreeServiceProviderFixture::new)
                .toList();
    }

    @Override
    public List<ListenerProviderContract> getEventProviders(ApplicationContract app) {
        return tree.list(id, "event").stream()
                .<ListenerProviderContract>map(TreeListenerProviderFixture::new)
                .toList();
    }

    @Override
    public List<CliRouteProviderContract> getCliProviders(ApplicationContract app) {
        return tree.list(id, "cli").stream()
                .<CliRouteProviderContract>map(TreeCliRouteProviderFixture::new)
                .toList();
    }

    @Override
    public List<HttpRouteProviderContract> getHttpProviders(ApplicationContract app) {
        return tree.list(id, "http").stream()
                .<HttpRouteProviderContract>map(TreeHttpRouteProviderFixture::new)
                .toList();
    }

    @Override
    public List<GrpcRouteProviderContract> getGrpcProviders(ApplicationContract app) {
        return tree.list(id, "grpc").stream()
                .<GrpcRouteProviderContract>map(TreeGrpcRouteProviderFixture::new)
                .toList();
    }
}
