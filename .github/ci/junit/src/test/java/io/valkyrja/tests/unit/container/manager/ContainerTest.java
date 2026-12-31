/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.container.manager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.throwable.exception.ContainerCyclicAliasException;
import io.valkyrja.container.throwable.exception.abstract_.ContainerInvalidArgumentException;
import io.valkyrja.tests.fixtures.container.ServiceFixture;
import io.valkyrja.tests.fixtures.container.SingletonFixture;
import io.valkyrja.tests.fixtures.container.provider.ProvidedFixture;
import io.valkyrja.tests.fixtures.container.provider.ProvidedSecondaryFixture;
import io.valkyrja.tests.fixtures.container.provider.ProviderFixture;
import io.valkyrja.tests.fixtures.container.provider.PublishingProviderFixture;
import io.valkyrja.tests.fixtures.container.vector.ContainerStepRunnerFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class ContainerTest {

    @SuppressWarnings("unchecked")
    private static <T> Class<T> raw(Class<?> type) {
        return (Class<T>) type;
    }

    @Test
    void bind() {
        var container = new Container();
        container.bind(ServiceFixture.class, ServiceFixture::make);

        assertTrue(container.has(ServiceFixture.class));
        assertTrue(container.isService(ServiceFixture.class));
        assertTrue(container.isPublished(ServiceFixture.class));
        assertFalse(container.isAlias(ServiceFixture.class));
        assertFalse(container.isSingleton(ServiceFixture.class));

        var service = container.get(ServiceFixture.class);
        assertInstanceOf(ServiceFixture.class, service);
        // A bound service returns a fresh instance each time.
        assertNotSame(service, container.get(ServiceFixture.class));
        assertNotSame(service, container.getService(ServiceFixture.class, Map.of()));
    }

    @Test
    void bindAlias() {
        var container = new Container();
        container.bind(ServiceFixture.class, ServiceFixture::make);
        container.bindAlias(CharSequence.class, raw(ServiceFixture.class));

        assertTrue(container.has(CharSequence.class));
        assertTrue(container.isAlias(CharSequence.class));
        assertTrue(container.isPublished(ServiceFixture.class));
        assertFalse(container.isService(CharSequence.class));

        Object service = container.get(CharSequence.class);
        assertInstanceOf(ServiceFixture.class, service);
        assertNotSame(service, container.get(CharSequence.class));
        assertInstanceOf(ServiceFixture.class, container.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void bindSingleton() {
        var container = new Container();
        container.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        assertTrue(container.has(SingletonFixture.class));
        assertTrue(container.isSingleton(SingletonFixture.class));
        assertTrue(container.isService(SingletonFixture.class));
        assertTrue(container.isPublished(SingletonFixture.class));
        assertFalse(container.isAlias(SingletonFixture.class));

        var service = container.get(SingletonFixture.class);
        assertInstanceOf(SingletonFixture.class, service);
        // A bound singleton returns the same instance each time.
        assertSame(service, container.get(SingletonFixture.class));
        assertSame(service, container.getSingleton(SingletonFixture.class));
    }

    @Test
    void provided() {
        var container = new Container();
        container.register(new ProviderFixture());

        assertTrue(container.has(ProvidedFixture.class));
    }

    @Test
    void getNonExistentThrows() {
        var container = new Container();

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.get(ApplicationContract.class));
    }

    @Test
    void getNonExistentSingletonThrows() {
        var container = new Container();

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.getSingleton(ServiceFixture.class));
    }

    @Test
    void getNonExistentAliasedThrows() {
        var container = new Container();

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.getAliased(ContainerTest.class, Map.of()));
    }

    @Test
    void getNonExistentServiceThrows() {
        var container = new Container();

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.getService(ServiceFixture.class, Map.of()));
    }

    @Test
    void getDataReflectsRegisteredCallbacks() {
        var container = new Container();
        container.register(new ProviderFixture());

        var data = container.getData();

        assertTrue(data.callbacks().containsKey(ProvidedFixture.class));
        assertTrue(data.callbacks().containsKey(ProvidedSecondaryFixture.class));
        assertTrue(data.aliases().isEmpty());
        assertTrue(data.services().isEmpty());
        assertTrue(data.singletons().isEmpty());
    }

    @Test
    void setFromDataImportsCallbacks() {
        var source = new Container();
        source.register(new ProviderFixture());
        var data = source.getData();

        var container = new Container();
        assertFalse(container.has(ProvidedFixture.class));

        container.setFromData(data);

        assertTrue(container.has(ProvidedFixture.class));
        assertTrue(container.getData().callbacks().containsKey(ProvidedFixture.class));
    }

    @Test
    void constructWithDataImportsCallbacks() {
        var source = new Container();
        source.register(new ProviderFixture());
        var data = source.getData();

        var container = new Container(data);

        assertTrue(container.has(ProvidedFixture.class));
        assertTrue(container.getData().callbacks().containsKey(ProvidedFixture.class));
    }

    @Test
    void getPublishesTheDeferredProviderThenResolvesItsBinding() {
        var container = new Container();
        container.register(new ProviderFixture());

        Object provided = container.get(ProvidedFixture.class);

        assertInstanceOf(ProvidedFixture.class, provided);
        assertTrue(container.isPublished(ProvidedFixture.class));
    }

    @Test
    void getUnboundTypeThrows() {
        var container = new Container();

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.get(SingletonFixture.class, Map.of()));
    }

    @Test
    void getBoundTypeResolvesThroughTheBinding() {
        var container = new Container();
        container.bind(SingletonFixture.class, (c, a) -> new SingletonFixture());

        var object = container.get(SingletonFixture.class, Map.of());

        assertInstanceOf(SingletonFixture.class, object);
    }

    @Test
    void getSingletonWithNullFactoryThrows() {
        var container = new Container();
        // Singleton factory yields null → the cache-put is skipped and the lookup ultimately fails.
        container.bindSingleton(SingletonFixture.class, (c, a) -> null);

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> container.getSingleton(SingletonFixture.class));
    }

    @Test
    void bindAliasRejectsAChainThatReturnsToTheAlias() {
        var container = new Container();
        container.bindAlias(CharSequence.class, raw(Runnable.class));

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> container.bindAlias(Runnable.class, raw(CharSequence.class)));
    }

    @Test
    void bindAliasRejectsALongerChainThatReturnsToTheAlias() {
        var container = new Container();
        container.bindAlias(CharSequence.class, raw(Runnable.class));
        container.bindAlias(Runnable.class, raw(ServiceFixture.class));

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> container.bindAlias(ServiceFixture.class, raw(CharSequence.class)));
    }

    @Test
    void bindAliasAllowsAChainThatDoesNotReturn() {
        var container = new Container();
        container.bindAlias(CharSequence.class, raw(Runnable.class));
        container.bindAlias(Runnable.class, raw(ServiceFixture.class));

        assertEquals(Runnable.class, container.getAliasedId(CharSequence.class));
        assertEquals(ServiceFixture.class, container.getAliasedId(Runnable.class));
        assertNull(container.getAliasedId(SingletonFixture.class));
    }

    @Test
    void bindAliasRejectsAnAliasOfItself() {
        var container = new Container();

        var exception =
                assertThrows(
                        ContainerCyclicAliasException.class,
                        () -> container.bindAlias(ServiceFixture.class, raw(ServiceFixture.class)));

        // No chain exists at this throw, so the message states the pair instead
        assertEquals(
                "Alias `" + ServiceFixture.class.getName() + "` cannot point at itself.",
                exception.getMessage());
    }

    @Test
    void setFromDataRejectsACyclicAliasMap() {
        var container = new Container();
        // setFromData is an entry point for aliases, so it validates them too
        var data =
                new ContainerData(
                        Map.of(
                                CharSequence.class,
                                Runnable.class,
                                Runnable.class,
                                CharSequence.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        assertThrows(ContainerCyclicAliasException.class, () -> container.setFromData(data));
    }

    @Test
    void constructorRejectsAnAliasOfItselfInTheMap() {
        var data =
                new ContainerData(
                        Map.of(ServiceFixture.class, ServiceFixture.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        assertThrows(ContainerCyclicAliasException.class, () -> new Container(data));
    }

    @Test
    void constructorAcceptsAMapOfAliasesThatDoNotReturn() {
        var data =
                new ContainerData(
                        Map.of(
                                CharSequence.class,
                                Runnable.class,
                                Runnable.class,
                                ServiceFixture.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        var container = new Container(data);

        assertEquals(Runnable.class, container.getAliasedId(CharSequence.class));
        assertEquals(ServiceFixture.class, container.getAliasedId(Runnable.class));
    }

    @Test
    void setFromDataLeavesTheAliasMapAloneWhenItIsCyclic() {
        var container = new Container();
        container.bindAlias(SingletonFixture.class, raw(ServiceFixture.class));
        var data =
                new ContainerData(
                        Map.of(
                                CharSequence.class,
                                Runnable.class,
                                Runnable.class,
                                CharSequence.class),
                        Map.of(ProvidedFixture.class, PublishingProviderFixture::publishProvided),
                        Map.of(ServiceFixture.class, ServiceFixture::make),
                        Map.of(SingletonFixture.class, SingletonFixture.class));

        assertThrows(ContainerCyclicAliasException.class, () -> container.setFromData(data));

        // The container a caller keeps holds no part of the rejected map
        assertEquals(ServiceFixture.class, container.getAliasedId(SingletonFixture.class));
        assertNull(container.getAliasedId(CharSequence.class));
        assertFalse(container.isService(ServiceFixture.class));
        assertFalse(container.isSingletonBinding(SingletonFixture.class));
        assertFalse(container.isDeferred(ProvidedFixture.class));
    }

    @Test
    void constructorRejectsACyclicAliasMap() {
        var data =
                new ContainerData(
                        Map.of(
                                CharSequence.class,
                                Runnable.class,
                                Runnable.class,
                                CharSequence.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        assertThrows(ContainerCyclicAliasException.class, () -> new Container(data));
    }

    @Test
    void setFromDataWalksAChainOnPastAnAliasTheContainerAlreadyHeld() {
        var container = new Container();
        container.bindAlias(CharSequence.class, raw(Runnable.class));
        var data =
                new ContainerData(
                        Map.of(ServiceFixture.class, CharSequence.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        // The walk leaves the incoming map at CharSequence and reads the installed alias
        container.setFromData(data);

        assertEquals(CharSequence.class, container.getAliasedId(ServiceFixture.class));
    }

    @Test
    void setFromDataRejectsAChainThatReturnsThroughAnAliasTheContainerAlreadyHeld() {
        var container = new Container();
        container.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        var data =
                new ContainerData(
                        Map.of(ServiceFixture.class, CharSequence.class),
                        Map.of(),
                        Map.of(),
                        Map.of());

        var throwable =
                assertThrows(
                        ContainerCyclicAliasException.class, () -> container.setFromData(data));

        // This site names the edge that closed the chain, not the pair the caller supplied
        assertEquals(
                "Alias `"
                        + CharSequence.class.getName()
                        + "` cannot reach `"
                        + ServiceFixture.class.getName()
                        + "`, because the chain from `"
                        + ServiceFixture.class.getName()
                        + "` returns to `"
                        + CharSequence.class.getName()
                        + "`.",
                throwable.getMessage());
    }

    @Test
    void getSingletonKeepsTheInstanceAFactoryRegisteredForItsOwnId() {
        var container = new Container();
        var published = new SingletonFixture();
        container.bindSingleton(
                raw(Runnable.class),
                (c, a) -> {
                    c.setSingleton(raw(Runnable.class), published);

                    return SingletonFixture.make(c, a);
                });

        // The factory put one in the map, so that is the one every reader gets
        assertSame(published, container.getSingleton(Runnable.class));
    }

    static Stream<Named<VectorCaseFixture>> provideBindVectors() {
        return VectorLoaderFixture.provide("container.manager.container.bind");
    }

    @ParameterizedTest
    @MethodSource("provideBindVectors")
    void bindVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideBindAliasVectors() {
        return VectorLoaderFixture.provide("container.manager.container.bind-alias");
    }

    @ParameterizedTest
    @MethodSource("provideBindAliasVectors")
    void bindAliasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideBindSingletonVectors() {
        return VectorLoaderFixture.provide("container.manager.container.bind-singleton");
    }

    @ParameterizedTest
    @MethodSource("provideBindSingletonVectors")
    void bindSingletonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("container.manager.container.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAliasedVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get-aliased");
    }

    @ParameterizedTest
    @MethodSource("provideGetAliasedVectors")
    void getAliasedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAliasedIdVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get-aliased-id");
    }

    @ParameterizedTest
    @MethodSource("provideGetAliasedIdVectors")
    void getAliasedIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetDataVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get-data");
    }

    @ParameterizedTest
    @MethodSource("provideGetDataVectors")
    void getDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetServiceVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get-service");
    }

    @ParameterizedTest
    @MethodSource("provideGetServiceVectors")
    void getServiceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetSingletonVectors() {
        return VectorLoaderFixture.provide("container.manager.container.get-singleton");
    }

    @ParameterizedTest
    @MethodSource("provideGetSingletonVectors")
    void getSingletonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide("container.manager.container.has");
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsAliasVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-alias");
    }

    @ParameterizedTest
    @MethodSource("provideIsAliasVectors")
    void isAliasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsDeferredVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-deferred");
    }

    @ParameterizedTest
    @MethodSource("provideIsDeferredVectors")
    void isDeferredVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsPublishedVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-published");
    }

    @ParameterizedTest
    @MethodSource("provideIsPublishedVectors")
    void isPublishedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsServiceVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-service");
    }

    @ParameterizedTest
    @MethodSource("provideIsServiceVectors")
    void isServiceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsSingletonVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-singleton");
    }

    @ParameterizedTest
    @MethodSource("provideIsSingletonVectors")
    void isSingletonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsSingletonBindingVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-singleton-binding");
    }

    @ParameterizedTest
    @MethodSource("provideIsSingletonBindingVectors")
    void isSingletonBindingVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsSingletonInstanceVectors() {
        return VectorLoaderFixture.provide("container.manager.container.is-singleton-instance");
    }

    @ParameterizedTest
    @MethodSource("provideIsSingletonInstanceVectors")
    void isSingletonInstanceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> providePublishVectors() {
        return VectorLoaderFixture.provide("container.manager.container.publish");
    }

    @ParameterizedTest
    @MethodSource("providePublishVectors")
    void publishVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideRegisterVectors() {
        return VectorLoaderFixture.provide("container.manager.container.register");
    }

    @ParameterizedTest
    @MethodSource("provideRegisterVectors")
    void registerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideSetFromDataVectors() {
        return VectorLoaderFixture.provide("container.manager.container.set-from-data");
    }

    @ParameterizedTest
    @MethodSource("provideSetFromDataVectors")
    void setFromDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideSetSingletonVectors() {
        return VectorLoaderFixture.provide("container.manager.container.set-singleton");
    }

    @ParameterizedTest
    @MethodSource("provideSetSingletonVectors")
    void setSingletonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }
}
