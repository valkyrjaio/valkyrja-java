/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.kernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.kernel.ChildApplication;
import io.valkyrja.application.kernel.Valkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.NativeChildContainer;
import io.valkyrja.tests.fixtures.application.data.ConfigVectorFixture;
import io.valkyrja.tests.fixtures.application.provider.tree.ProviderTreeFixture;
import io.valkyrja.tests.fixtures.container.SingletonFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ChildApplication}: own container, all other methods delegate to parent. */
final class ChildApplicationTest {

    private Valkyrja parent;
    private ChildApplication child;
    private NativeChildContainer childContainer;

    private static Config configWith(List<Consumer<ApplicationContract>> callbacks) {
        return new Config(
                "App",
                System.getProperty("user.dir"),
                "1.0.0",
                "production",
                false,
                "UTC",
                "secret_app_key",
                "app/provider/data",
                "app.provider.data",
                List.of(),
                callbacks);
    }

    @BeforeEach
    void setUp() {
        var config = new Config();
        var parentContainer = new Container();
        parent = new Valkyrja(parentContainer, config);

        childContainer = new NativeChildContainer(parentContainer);
        child = new ChildApplication(parent, childContainer);
    }

    // getContainer

    @Test
    void getContainerReturnsChildContainer() {
        assertSame(childContainer, child.getContainer());
        assertNotSame(parent.getContainer(), child.getContainer());
    }

    // publishProviderCallbacks — delegates to parent, parent app is passed

    @Test
    void publishProviderCallbacksDelegatesToParent() {
        var received = new ArrayList<ApplicationContract>();

        List<Consumer<ApplicationContract>> callbacks = List.of(received::add);
        var parentContainer = new Container();
        var localParent = new Valkyrja(parentContainer, configWith(callbacks));
        var localChild =
                new ChildApplication(localParent, new NativeChildContainer(parentContainer));

        localChild.publishProviderCallbacks();

        // The callback must be invoked with the parent application, not the child.
        assertEquals(1, received.size());
        assertSame(localParent, received.get(0));
        assertNotSame(localChild, received.get(0));
    }

    // Delegation — all non-container methods return the parent's values

    @Test
    void getProvidersDelegatesToParent() {
        assertSame(parent.getProviders(), child.getProviders());
    }

    @Test
    void getContainerProvidersDelegatesToParent() {
        assertEquals(parent.getContainerProviders(), child.getContainerProviders());
    }

    @Test
    void getEventProvidersDelegatesToParent() {
        assertEquals(parent.getEventProviders(), child.getEventProviders());
    }

    @Test
    void getCliProvidersDelegatesToParent() {
        assertEquals(parent.getCliProviders(), child.getCliProviders());
    }

    @Test
    void getHttpProvidersDelegatesToParent() {
        assertEquals(parent.getHttpProviders(), child.getHttpProviders());
    }

    @Test
    void getGrpcProvidersDelegatesToParent() {
        assertEquals(parent.getGrpcProviders(), child.getGrpcProviders());
    }

    @Test
    void getDebugModeDelegatesToParent() {
        assertEquals(parent.getDebugMode(), child.getDebugMode());
    }

    @Test
    void getEnvironmentDelegatesToParent() {
        assertEquals(parent.getEnvironment(), child.getEnvironment());
    }

    @Test
    void getVersionDelegatesToParent() {
        assertEquals(parent.getVersion(), child.getVersion());
    }

    // Container isolation — child writes must not reach the parent container

    @Test
    void childContainerWriteDoesNotAffectParentContainer() {
        var instance = new SingletonFixture();
        child.getContainer().setSingleton(SingletonFixture.class, instance);

        assertFalse(parent.getContainer().isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void childContainerServesItsOwnRegistrations() {
        var instance = new SingletonFixture();
        child.getContainer().setSingleton(SingletonFixture.class, instance);

        assertSame(instance, child.getContainer().getSingleton(SingletonFixture.class));
    }

    // Alternative container type — ChildContainer (portable default)

    @Test
    void worksWithChildContainer() {
        var parentContainer = new Container();
        var localParent = new Valkyrja(parentContainer, new Config());
        var data = (ContainerData) parentContainer.getData();
        var localChildContainer = new ChildContainer(parentContainer, data);
        var localChild = new ChildApplication(localParent, localChildContainer);

        assertSame(localChildContainer, localChild.getContainer());
        assertEquals(localParent.getEnvironment(), localChild.getEnvironment());
        assertEquals(localParent.getVersion(), localChild.getVersion());
    }

    // Multiple children — independent containers, same parent delegation

    @Test
    void multipleChildrenHaveIndependentContainers() {
        var child2Container = new NativeChildContainer((Container) parent.getContainer());
        var child2 = new ChildApplication(parent, child2Container);

        assertNotSame(child.getContainer(), child2.getContainer());
        assertEquals(child.getEnvironment(), child2.getEnvironment());
    }

    @Test
    void multipleChildrenContainerWritesAreIsolatedFromEachOther() {
        var child2Container = new NativeChildContainer((Container) parent.getContainer());
        var child2 = new ChildApplication(parent, child2Container);

        var instance = new SingletonFixture();
        child.getContainer().setSingleton(SingletonFixture.class, instance);

        assertFalse(child2.getContainer().isSingletonInstance(SingletonFixture.class));
    }

    /** Get the parent settings of a vector input. An input with no parent settings has none. */
    private static Map<String, @Nullable Object> parentInputOf(VectorCaseFixture vectorCase) {
        Object parentInput = vectorCase.inputMap().get("parent");

        if (parentInput == null) {
            return Map.of();
        }

        if (!(parentInput instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture("The input `parent` is not a map");
        }

        Map<String, @Nullable Object> settings = new LinkedHashMap<>();

        map.forEach((key, value) -> settings.put(String.valueOf(key), value));

        return settings;
    }

    /** Construct a child over a parent built from the parent settings of a vector input. */
    private static ChildApplication childOf(VectorCaseFixture vectorCase) {
        var parentContainer = new Container();
        var parentApplication =
                new Valkyrja(
                        parentContainer, ConfigVectorFixture.config(parentInputOf(vectorCase)));

        return new ChildApplication(parentApplication, new NativeChildContainer(parentContainer));
    }

    static Stream<Named<VectorCaseFixture>> provideGetContainerVectors() {
        return VectorLoaderFixture.provide("application.kernel.child-application.get-container");
    }

    @ParameterizedTest
    @MethodSource("provideGetContainerVectors")
    void getContainerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var parentContainer = new Container();
                    var parentApplication =
                            new Valkyrja(
                                    parentContainer,
                                    ConfigVectorFixture.config(parentInputOf(vectorCase)));
                    var ownContainer = new NativeChildContainer(parentContainer);
                    var childApplication = new ChildApplication(parentApplication, ownContainer);

                    return Map.of(
                            "isChildContainer",
                            childApplication.getContainer() == ownContainer,
                            "isParentContainer",
                            childApplication.getContainer() == parentContainer);
                });
    }

    static Stream<Named<VectorCaseFixture>> providePublishProviderCallbacksVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.publish-provider-callbacks");
    }

    @ParameterizedTest
    @MethodSource("providePublishProviderCallbacksVectors")
    void publishProviderCallbacksVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> parentInput = parentInputOf(vectorCase);

                    if (!(parentInput.get("callbacks") instanceof Integer count)) {
                        throw new VectorConsumerErrorFixture("The input `callbacks` is not an int");
                    }

                    List<ApplicationContract> received = new ArrayList<>();
                    Consumer<ApplicationContract> callback = received::add;
                    var parentContainer = new Container();
                    var parentApplication =
                            new Valkyrja(
                                    parentContainer,
                                    ConfigVectorFixture.config(
                                            parentInput, Collections.nCopies(count, callback)));
                    var childApplication =
                            new ChildApplication(
                                    parentApplication, new NativeChildContainer(parentContainer));

                    childApplication.publishProviderCallbacks();

                    String receiver = "another application";

                    if (received.stream().allMatch(app -> app == parentApplication)) {
                        receiver = "parent";
                    } else if (received.stream().allMatch(app -> app == childApplication)) {
                        receiver = "child";
                    }

                    return Map.of("calls", received.size(), "received", receiver);
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetProvidersVectors() {
        return VectorLoaderFixture.provide("application.kernel.child-application.get-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetProvidersVectors")
    void getProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetContainerProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.get-container-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetContainerProvidersVectors")
    void getContainerProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getContainerProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetEventProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.get-event-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetEventProvidersVectors")
    void getEventProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getEventProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetCliProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.get-cli-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetCliProvidersVectors")
    void getCliProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getCliProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetHttpProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.get-http-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetHttpProvidersVectors")
    void getHttpProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getHttpProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetGrpcProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.kernel.child-application.get-grpc-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetGrpcProvidersVectors")
    void getGrpcProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> ProviderTreeFixture.idsOf(childOf(vectorCase).getGrpcProviders()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetDebugModeVectors() {
        return VectorLoaderFixture.provide("application.kernel.child-application.get-debug-mode");
    }

    @ParameterizedTest
    @MethodSource("provideGetDebugModeVectors")
    void getDebugModeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> childOf(vectorCase).getDebugMode());
    }

    static Stream<Named<VectorCaseFixture>> provideGetEnvironmentVectors() {
        return VectorLoaderFixture.provide("application.kernel.child-application.get-environment");
    }

    @ParameterizedTest
    @MethodSource("provideGetEnvironmentVectors")
    void getEnvironmentVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> childOf(vectorCase).getEnvironment());
    }

    static Stream<Named<VectorCaseFixture>> provideGetVersionVectors() {
        return VectorLoaderFixture.provide("application.kernel.child-application.get-version");
    }

    @ParameterizedTest
    @MethodSource("provideGetVersionVectors")
    void getVersionVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> childOf(vectorCase).getVersion());
    }
}
