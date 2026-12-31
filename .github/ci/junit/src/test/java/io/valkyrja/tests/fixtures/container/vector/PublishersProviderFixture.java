/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.container.vector;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/** A service provider whose publishers a container vector states, including a null one. */
public final class PublishersProviderFixture implements ServiceProviderContract {

    private final Map<Class<?>, @Nullable Consumer<ContainerContract>> publishers;

    /**
     * @param publishers The publish callback, or null, for each id, in the order of the vector
     */
    public PublishersProviderFixture(
            Map<Class<?>, @Nullable Consumer<ContainerContract>> publishers) {
        this.publishers = Collections.unmodifiableMap(new LinkedHashMap<>(publishers));
    }

    @Override
    public Map<Class<?>, Consumer<ContainerContract>> publishers() {
        return publishers;
    }
}
