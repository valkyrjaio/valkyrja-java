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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.throwable.exception.ContainerCyclicAliasException;
import io.valkyrja.container.throwable.exception.ContainerInvalidReferenceException;
import io.valkyrja.container.throwable.exception.abstract_.ContainerInvalidArgumentException;
import io.valkyrja.tests.fixtures.container.ServiceFixture;
import io.valkyrja.tests.fixtures.container.SingletonFixture;
import io.valkyrja.tests.fixtures.container.provider.BindingProviderFixture;
import io.valkyrja.tests.fixtures.container.provider.ProvidedFixture;
import io.valkyrja.tests.fixtures.container.provider.PublishingProviderFixture;
import io.valkyrja.tests.fixtures.container.vector.ContainerStepRunnerFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Per-request child container delegating to the parent through the contract only. */
final class ChildContainerTest {

    private Container parent;
    private ChildContainer child;

    @SuppressWarnings("unchecked")
    private static <T> Class<T> raw(Class<?> type) {
        return (Class<T>) type;
    }

    /** Build a child from the current parent state (callbacks + singletons are copied). */
    private ChildContainer createChild() {
        return new ChildContainer(parent, (ContainerData) parent.getData());
    }

    @BeforeEach
    void setUp() {
        parent = new Container();
        child = createChild();
    }

    @Test
    void isAliasFromParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));

        assertTrue(child.isAlias(CharSequence.class));
        assertFalse(child.isAlias(Runnable.class));
    }

    @Test
    void isAliasFromChild() {
        child.bind(ServiceFixture.class, ServiceFixture::make);
        child.bindAlias(Runnable.class, raw(ServiceFixture.class));

        assertTrue(child.isAlias(Runnable.class));
        assertFalse(parent.isAlias(Runnable.class));
    }

    @Test
    void isServiceFromParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);

        assertTrue(child.isService(ServiceFixture.class));
        assertFalse(child.isService(SingletonFixture.class));
    }

    @Test
    void isServiceFromChild() {
        child.bind(ServiceFixture.class, ServiceFixture::make);

        assertTrue(child.isService(ServiceFixture.class));
        assertFalse(parent.isService(ServiceFixture.class));
    }

    @Test
    void isSingletonBindingFromParent() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        var freshChild = createChild();

        assertTrue(freshChild.isSingletonBinding(SingletonFixture.class));
        assertTrue(freshChild.isSingleton(SingletonFixture.class));
        assertFalse(freshChild.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void isSingletonInstanceFromParent() {
        parent.setSingleton(SingletonFixture.class, new SingletonFixture());

        assertTrue(child.isSingletonInstance(SingletonFixture.class));
        assertTrue(child.isSingleton(SingletonFixture.class));
    }

    @Test
    void isSingletonBindingFromChild() {
        child.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        assertTrue(child.isSingletonBinding(SingletonFixture.class));
        assertFalse(parent.isSingletonBinding(SingletonFixture.class));
    }

    @Test
    void isSingletonInstanceFromChild() {
        child.setSingleton(SingletonFixture.class, new SingletonFixture());

        assertTrue(child.isSingletonInstance(SingletonFixture.class));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void hasFromParentWhenRegisteredInParent() {
        parent.register(new BindingProviderFixture());
        var freshChild = createChild();

        assertTrue(freshChild.has(ProvidedFixture.class));
    }

    @Test
    void hasFromChildWhenRegisteredInChild() {
        child.register(new BindingProviderFixture());

        assertTrue(child.has(ProvidedFixture.class));
        assertFalse(parent.has(ProvidedFixture.class));
    }

    @Test
    void isPublishedFromParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);

        assertTrue(child.isPublished(ServiceFixture.class));
    }

    @Test
    void isPublishedFromChild() {
        child.bind(ServiceFixture.class, ServiceFixture::make);

        assertTrue(child.isPublished(ServiceFixture.class));
        assertFalse(parent.isPublished(ServiceFixture.class));
    }

    @Test
    void getSingletonFromParentBinding() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        var freshChild = createChild();

        var instance = freshChild.getSingleton(SingletonFixture.class);

        assertInstanceOf(SingletonFixture.class, instance);
        assertSame(instance, freshChild.getSingleton(SingletonFixture.class));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getSingletonLeavesTheTwoContainersHoldingDifferentObjects() {
        var registered = new SingletonFixture();
        parent.bindSingleton(
                SingletonFixture.class,
                (c, a) -> {
                    c.setSingleton(SingletonFixture.class, registered);

                    return new SingletonFixture();
                });
        var freshChild = createChild();

        // The parent runs its own factory, so the registration lands in the parent and
        // the child caches what the factory returned
        var fromChild = freshChild.getSingleton(SingletonFixture.class);

        assertSame(registered, parent.getSingleton(SingletonFixture.class));
        assertNotSame(registered, fromChild);
        assertSame(fromChild, freshChild.getSingleton(SingletonFixture.class));
    }

    @Test
    void getSingletonFromParentInstance() {
        var parentInstance = new SingletonFixture();
        parent.setSingleton(SingletonFixture.class, parentInstance);

        assertSame(parentInstance, child.getSingleton(SingletonFixture.class));
    }

    @Test
    void getSingletonFromChildOverridesParent() {
        var parentInstance = new SingletonFixture();
        parent.setSingleton(SingletonFixture.class, parentInstance);
        var childInstance = new SingletonFixture();
        child.setSingleton(SingletonFixture.class, childInstance);

        assertSame(childInstance, child.getSingleton(SingletonFixture.class));
        assertNotSame(parentInstance, child.getSingleton(SingletonFixture.class));
    }

    @Test
    void childSingletonDoesNotPolluteParent() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        var freshChild = createChild();

        var childInstance = freshChild.getSingleton(SingletonFixture.class);

        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
        assertNotNull(childInstance);
    }

    @Test
    void getServiceFromParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);

        var instance = child.getService(ServiceFixture.class, Map.of());

        assertInstanceOf(ServiceFixture.class, instance);
        assertNotSame(instance, child.getService(ServiceFixture.class, Map.of()));
    }

    @Test
    void getServiceFromChild() {
        child.bind(ServiceFixture.class, ServiceFixture::make);

        assertInstanceOf(ServiceFixture.class, child.getService(ServiceFixture.class, Map.of()));
        assertFalse(parent.isService(ServiceFixture.class));
    }

    @Test
    void getAliasedFromParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));

        assertInstanceOf(ServiceFixture.class, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedFromChild() {
        child.bind(ServiceFixture.class, ServiceFixture::make);
        child.bindAlias(Runnable.class, raw(ServiceFixture.class));

        assertInstanceOf(ServiceFixture.class, child.getAliased(Runnable.class, Map.of()));
        assertFalse(parent.isAlias(Runnable.class));
    }

    @Test
    void parentStateUnchangedAfterChildOperations() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.register(new BindingProviderFixture());
        var freshChild = createChild();

        var aliasesBefore = parent.getData().aliases();
        var servicesBefore = parent.getData().services();
        var singletonsBefore = parent.getData().singletons();
        var singletonInstanceBefore = parent.isSingletonInstance(SingletonFixture.class);
        var providedPublishedBefore = parent.isPublished(ProvidedFixture.class);

        freshChild.get(ServiceFixture.class);
        freshChild.getService(ServiceFixture.class, Map.of());
        freshChild.getAliased(CharSequence.class, Map.of());
        freshChild.getSingleton(SingletonFixture.class);
        freshChild.get(ProvidedFixture.class);

        assertEquals(aliasesBefore, parent.getData().aliases());
        assertEquals(servicesBefore, parent.getData().services());
        assertEquals(singletonsBefore, parent.getData().singletons());
        assertEquals(singletonInstanceBefore, parent.isSingletonInstance(SingletonFixture.class));
        assertEquals(providedPublishedBefore, parent.isPublished(ProvidedFixture.class));
    }

    @Test
    void providerFromChildPublishedInChild() {
        child.register(new BindingProviderFixture());

        assertTrue(child.has(ProvidedFixture.class));
        assertInstanceOf(ProvidedFixture.class, child.get(ProvidedFixture.class));
        assertFalse(parent.isPublished(ProvidedFixture.class));
    }

    @Test
    void providerFromParentPublishedInChild() {
        parent.register(new BindingProviderFixture());
        var freshChild = createChild();

        assertTrue(freshChild.has(ProvidedFixture.class));
        assertInstanceOf(ProvidedFixture.class, freshChild.get(ProvidedFixture.class));
        assertFalse(parent.isPublished(ProvidedFixture.class));
    }

    @Test
    void publishUnknownIsNoOp() {
        child.publish(SingletonFixture.class);

        assertFalse(child.isPublished(SingletonFixture.class));
    }

    @Test
    void resolvesServiceFromParentThenChild() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        var freshChild = createChild();
        assertNotNull(freshChild.getService(ServiceFixture.class, java.util.Map.of()));

        freshChild.bind(SingletonFixture.class, SingletonFixture::make);
        assertNotNull(freshChild.getService(SingletonFixture.class, java.util.Map.of()));
    }

    @Test
    void resolvesAliasFromParentThenChild() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        var freshChild = createChild();
        assertNotNull(freshChild.get(CharSequence.class));

        freshChild.bind(ServiceFixture.class, ServiceFixture::make);
        freshChild.bindAlias(Runnable.class, raw(ServiceFixture.class));
        assertNotNull(freshChild.get(Runnable.class));
    }

    @Test
    void getAliasedThrowsWhenNeitherHasAlias() {
        // Neither child nor parent has the alias → falls through to the failing super lookup.
        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> child.getAliased(Runnable.class, Map.of()));
    }

    @Test
    void getAliasedIdReadsTheChildThenTheParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        ChildContainer localChild = createChild();

        assertEquals(ServiceFixture.class, localChild.getAliasedId(CharSequence.class));
        assertNull(localChild.getAliasedId(Runnable.class));

        localChild.bindAlias(Runnable.class, raw(SingletonFixture.class));

        assertEquals(SingletonFixture.class, localChild.getAliasedId(Runnable.class));
    }

    @Test
    void snapshotChildResolvesAnUnbuiltParentSingletonItself() {
        // Boot: two singletons on the parent, one resolved before any child exists
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindSingleton(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        Object shared = parent.getSingleton(SingletonFixture.class);

        // The request loop begins from one snapshot
        ChildContainer localChild = createChild();

        // The resolved one is shared, and the unresolved one is the child's own
        assertSame(shared, localChild.get(SingletonFixture.class, Map.of()));
        assertInstanceOf(ServiceFixture.class, localChild.get(ServiceFixture.class, Map.of()));
        assertFalse(parent.isSingletonInstance(ServiceFixture.class));

        // The alias reaches the same copy, so the request holds one instance of it
        assertSame(
                localChild.get(ServiceFixture.class, Map.of()),
                localChild.get(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(ServiceFixture.class));
    }

    @Test
    void getAliasedReusesAParentSingletonTheParentAlreadyBuilt() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        Object shared = parent.getSingleton(SingletonFixture.class);
        ChildContainer localChild = createChild();

        // The parent holds the instance, so the alias reaches it rather than rebuilding
        assertSame(shared, localChild.get(Runnable.class, Map.of()));
    }

    @Test
    void getAliasedPublishesADeferredParentTargetInTheChild() {
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        ChildContainer localChild = createChild();

        // The child holds the same callback, so it publishes into itself
        Object fromId = localChild.get(ProvidedFixture.class, Map.of());
        Object fromAlias = localChild.get(CharSequence.class, Map.of());

        assertSame(fromId, fromAlias);
        assertFalse(parent.isPublished(ProvidedFixture.class));
        assertFalse(parent.isSingletonInstance(ProvidedFixture.class));
    }

    @Test
    void getAliasedStopsWhereTheParentStops() {
        // The parent answers Runnable as a singleton, so it never reaches the rest
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        parent.bindSingleton(raw(Runnable.class), SingletonFixture::make);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        ChildContainer localChild = createChild();

        assertInstanceOf(
                SingletonFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(Runnable.class));
    }

    @Test
    void aChainOntoAnUnbuiltParentSingletonResolvesInTheChild() {
        // outer → middle → the singleton, none of it built in the parent
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        ChildContainer localChild = createChild();

        Object instance = localChild.get(CharSequence.class, Map.of());

        assertInstanceOf(SingletonFixture.class, instance);
        assertSame(instance, localChild.get(SingletonFixture.class, Map.of()));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getAliasedReusesAParentTargetTheParentAlreadyPublished() {
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        // The parent publishes at boot, so the request reuses what it holds
        Object shared = parent.get(ProvidedFixture.class, Map.of());
        ChildContainer localChild = createChild();

        assertSame(shared, localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedStopsAtAParentServiceInTheChain() {
        // The parent answers Runnable as a service, so it never reaches the rest
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        parent.bind(raw(Runnable.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        ChildContainer localChild = createChild();

        assertInstanceOf(ServiceFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getAliasedStopsAtADeferredHopInTheChain() {
        // The parent publishes before it reads any map, so it stops at the deferred hop
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        parent.bindAlias(ProvidedFixture.class, raw(ServiceFixture.class));
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        ChildContainer localChild = createChild();

        // The child holds the same callback, so it publishes into itself
        Object fromId = localChild.get(ProvidedFixture.class, Map.of());

        assertSame(fromId, localChild.getAliased(CharSequence.class, Map.of()));
        assertFalse(parent.isPublished(ProvidedFixture.class));
        assertFalse(parent.isSingletonInstance(ProvidedFixture.class));
    }

    @Test
    void getAliasedStopsAtAParentInstanceInTheChain() {
        // The parent holds Runnable as an instance, so it never reaches the rest
        var shared = new SingletonFixture();
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        parent.setSingleton(raw(Runnable.class), shared);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        ChildContainer localChild = createChild();

        assertSame(shared, localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void bindAliasEndsTheWalkOnACycleAcrossTheTwoContainers() {
        ChildContainer localChild = createChild();
        localChild.setFromData(
                new ContainerData(
                        Map.of(Runnable.class, CharSequence.class), Map.of(), Map.of(), Map.of()));
        // The parent checks only its own map, so a later binding can still close a chain
        parent.bindAlias(CharSequence.class, raw(Runnable.class));

        // The pair is no part of that chain, so the walk ends rather than spinning
        localChild.bindAlias(ServiceFixture.class, raw(CharSequence.class));

        assertEquals(CharSequence.class, localChild.getAliasedId(ServiceFixture.class));
    }

    @Test
    void getAliasedThrowsForACycleANestedParentHolds() {
        ChildContainer middle = createChild();
        middle.bindAlias(Runnable.class, raw(CharSequence.class));
        // The grandparent checks only its own map, so a later binding closes a chain
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        ChildContainer localChild = new ChildContainer(middle, new ContainerData());

        var exception =
                assertThrows(
                        ContainerCyclicAliasException.class,
                        () -> localChild.get(CharSequence.class));

        assertEquals(
                "Alias `"
                        + Runnable.class.getName()
                        + "` cannot reach `"
                        + CharSequence.class.getName()
                        + "`, because the chain from `"
                        + CharSequence.class.getName()
                        + "` returns to `"
                        + Runnable.class.getName()
                        + "`.",
                exception.getMessage());
    }

    @Test
    void getAliasedWalksPastAHopTheParentPublishedWithoutBindingIt() {
        // The publisher binds nothing for its own type, so the parent reads on past it
        Map<Class<?>, Consumer<ContainerContract>> callbacks =
                Map.of(ProvidedFixture.class, container -> {});
        parent.setFromData(new ContainerData(Map.of(), callbacks, Map.of(), Map.of()));
        parent.publish(ProvidedFixture.class);
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        parent.bindAlias(ProvidedFixture.class, raw(SingletonFixture.class));
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        ChildContainer localChild = createChild();

        assertInstanceOf(
                SingletonFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
        // The walk reaches the unbuilt singleton, so the child builds it
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void setFromDataRejectsAChainThatReturnsThroughTheParent() {
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        ChildContainer localChild = createChild();
        var data =
                new ContainerData(
                        Map.of(Runnable.class, CharSequence.class), Map.of(), Map.of(), Map.of());

        assertThrows(ContainerCyclicAliasException.class, () -> localChild.setFromData(data));
    }

    @Test
    void getAliasedTakesTheParentInstanceExitBeforeTheMarkerRead() {
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        Object shared = parent.getSingleton(raw(SingletonFixture.class));
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        var scoped = new SingletonFixture();
        localChild.setSingleton(raw(SingletonFixture.class), scoped);

        // The child copied the marker, so only the parent's instance keeps the alias there
        assertSame(shared, localChild.getAliased(CharSequence.class, Map.of()));
        assertNotSame(scoped, localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedAnswersFromTheParentWhenTheChildHoldsTheTarget() {
        var shared = new SingletonFixture();
        var scoped = new SingletonFixture();
        parent.setSingleton(SingletonFixture.class, shared);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        localChild.setSingleton(SingletonFixture.class, scoped);

        // The alias belongs to the parent, so the parent answers it from its own maps
        assertSame(shared, localChild.getAliased(CharSequence.class, Map.of()));
        assertSame(scoped, localChild.get(SingletonFixture.class, Map.of()));
    }

    @Test
    void getAliasedThrowsWhenOnlyTheChildHoldsTheTarget() {
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        localChild.setSingleton(SingletonFixture.class, new SingletonFixture());

        // The parent reads none of the child's maps, so it has nothing to answer with
        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void setFromDataAcceptsDataWithNoAliasWhenAChainAlreadyReturns() {
        ChildContainer localChild = createChild();
        localChild.setFromData(
                new ContainerData(
                        Map.of(Runnable.class, CharSequence.class), Map.of(), Map.of(), Map.of()));
        // The parent closes the chain after the child was built
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        Map<Class<?>, BiFunction<ContainerContract, Map<String, Object>, Object>> services =
                Map.of(ServiceFixture.class, ServiceFixture::make);

        // The call carries no alias, so a chain the container already held is no part of it
        localChild.setFromData(new ContainerData(Map.of(), Map.of(), services, Map.of()));

        assertTrue(localChild.isService(ServiceFixture.class));
    }

    @Test
    void aParentFactoryCachesItsSingletonDependencyInTheParent() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bind(
                raw(Runnable.class),
                (container, arguments) -> {
                    container.get(SingletonFixture.class, Map.of());

                    return ServiceFixture.make(container, arguments);
                });
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        ChildContainer localChild = createChild();

        localChild.getAliased(CharSequence.class, Map.of());

        // The parent answers the alias, so what its factory resolves caches in the parent
        assertTrue(parent.isSingletonInstance(SingletonFixture.class));

        // Every later request reads that one instance, whichever thread built it
        Object dependency = parent.getSingleton(SingletonFixture.class);
        createChild().getAliased(CharSequence.class, Map.of());

        assertSame(dependency, parent.getSingleton(SingletonFixture.class));
    }

    @Test
    void getAliasedThrowsForACycleTwoWalksCross() {
        // Markers with no service entry, so each walk stops at the hop it reaches
        parent.setFromData(
                new ContainerData(
                        Map.of(),
                        Map.of(),
                        Map.of(),
                        Map.of(
                                CharSequence.class,
                                CharSequence.class,
                                Runnable.class,
                                Runnable.class)));
        ChildContainer middle = createChild();
        middle.bindAlias(Runnable.class, raw(CharSequence.class));
        // The parent closes the chain after the middle container was built
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        var localChild = new ChildContainer(middle, new ContainerData());

        var throwable =
                assertThrows(
                        ContainerCyclicAliasException.class,
                        () -> localChild.get(CharSequence.class, Map.of()));

        assertEquals(
                "Alias `java.lang.CharSequence` cannot reach `java.lang.Runnable`, because the"
                        + " chain from `java.lang.Runnable` returns to `java.lang.CharSequence`.",
                throwable.getMessage());
    }

    @Test
    void setFromDataAcceptsAnAliasThatOnlyReachesAChainItIsNoPartOf() {
        ChildContainer localChild = createChild();
        localChild.setFromData(
                new ContainerData(
                        Map.of(Runnable.class, CharSequence.class), Map.of(), Map.of(), Map.of()));
        // The parent closes the chain after the child was built
        parent.bindAlias(CharSequence.class, raw(Runnable.class));

        // bindAlias accepts the same pair, so this entry point accepts it too
        localChild.setFromData(
                new ContainerData(
                        Map.of(ServiceFixture.class, CharSequence.class),
                        Map.of(),
                        Map.of(),
                        Map.of()));

        assertEquals(CharSequence.class, localChild.getAliasedId(ServiceFixture.class));
    }

    @Test
    void getAliasedDelegatesWhenTheSnapshotOmitsTheParentMarker() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        var localChild = new ChildContainer(parent, new ContainerData());

        // The child holds no marker, so it leaves the target to the parent
        assertSame(
                localChild.getAliased(CharSequence.class, Map.of()),
                localChild.getAliased(CharSequence.class, Map.of()));
        assertTrue(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getAliasedKeepsAParentBindingWhenTheChildShadowsItWithASingleton() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        ChildContainer localChild = createChild();
        localChild.bindSingleton(raw(ServiceFixture.class), SingletonFixture::make);

        // The parent would build its own binding, so the alias stays with the parent
        assertInstanceOf(ServiceFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
        assertInstanceOf(SingletonFixture.class, localChild.get(ServiceFixture.class, Map.of()));
    }

    @Test
    void getAliasedThrowsWhenOnlyTheChildBindsTheTarget() {
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        localChild.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        // The parent declares the alias and holds no target, so it has nothing to answer
        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedDelegatesWhenTheSnapshotOmitsTheParentCallback() {
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        var localChild = new ChildContainer(parent, new ContainerData());

        // The child holds no callback, so it leaves the publish to the parent
        assertInstanceOf(
                ProvidedFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
        assertTrue(parent.isPublished(ProvidedFixture.class));
    }

    @Test
    void getAliasedReachesTheChildBindingWhenTheParentNeverBuiltTheSingleton() {
        parent.bindSingleton(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        ChildContainer localChild = createChild();
        localChild.bind(raw(ServiceFixture.class), (c, a) -> new SingletonFixture());

        // The child holds the copied marker, so it resolves the target with its own binding
        assertInstanceOf(
                SingletonFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedAnswersAFactoryThatRegisteredItsOwnIdWhileItRan() {
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        // This class hands a parent factory to the parent, so the child runs its own
        localChild.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    var instance = new SingletonFixture();
                    container.setSingleton(raw(SingletonFixture.class), instance);
                    container.get(CharSequence.class, Map.of());

                    return instance;
                });

        // The factory registered the target, so the alias answers rather than throwing
        assertInstanceOf(
                SingletonFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedThrowsForAChainAFactoryCloses() {
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        // The factory registers nothing for its own id, so the chain returns to it
        localChild.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(CharSequence.class, Map.of());

                    return new SingletonFixture();
                });

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedThrowsForAChainAFactoryClosesAfterANestedAliasReturned() {
        parent.bindSingleton(raw(ServiceFixture.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        ChildContainer localChild = createChild();
        // The nested alias returns first, so only a release that waits for the outer
        // resolution leaves the target in flight for the re-entry
        localChild.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(Runnable.class, Map.of());
                    container.get(CharSequence.class, Map.of());

                    return new SingletonFixture();
                });

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> localChild.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedHoldsTheOuterTargetWhileANestedAliasResolves() {
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        parent.bindSingleton(raw(ServiceFixture.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));
        ChildContainer localChild = createChild();
        // The second alias resolves inside the first, so the guard holds two targets
        localChild.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(Runnable.class, Map.of());

                    return new SingletonFixture();
                });

        // The nested target leaves the outer one in flight, so neither chain reads the other
        assertInstanceOf(
                SingletonFixture.class, localChild.getAliased(CharSequence.class, Map.of()));
    }

    static Stream<Named<VectorCaseFixture>> provideBindAliasVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.bind-alias");
    }

    @ParameterizedTest
    @MethodSource("provideBindAliasVectors")
    void bindAliasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAliasedVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.get-aliased");
    }

    @ParameterizedTest
    @MethodSource("provideGetAliasedVectors")
    void getAliasedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAliasedIdVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.get-aliased-id");
    }

    @ParameterizedTest
    @MethodSource("provideGetAliasedIdVectors")
    void getAliasedIdVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetServiceVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.get-service");
    }

    @ParameterizedTest
    @MethodSource("provideGetServiceVectors")
    void getServiceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetSingletonVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.get-singleton");
    }

    @ParameterizedTest
    @MethodSource("provideGetSingletonVectors")
    void getSingletonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.has");
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsAliasVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.is-alias");
    }

    @ParameterizedTest
    @MethodSource("provideIsAliasVectors")
    void isAliasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsPublishedVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.is-published");
    }

    @ParameterizedTest
    @MethodSource("provideIsPublishedVectors")
    void isPublishedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsServiceVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.is-service");
    }

    @ParameterizedTest
    @MethodSource("provideIsServiceVectors")
    void isServiceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsSingletonBindingVectors() {
        return VectorLoaderFixture.provide(
                "container.manager.child-container.is-singleton-binding");
    }

    @ParameterizedTest
    @MethodSource("provideIsSingletonBindingVectors")
    void isSingletonBindingVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsSingletonInstanceVectors() {
        return VectorLoaderFixture.provide(
                "container.manager.child-container.is-singleton-instance");
    }

    @ParameterizedTest
    @MethodSource("provideIsSingletonInstanceVectors")
    void isSingletonInstanceVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> providePublishVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.publish");
    }

    @ParameterizedTest
    @MethodSource("providePublishVectors")
    void publishVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }

    static Stream<Named<VectorCaseFixture>> provideSetFromDataVectors() {
        return VectorLoaderFixture.provide("container.manager.child-container.set-from-data");
    }

    @ParameterizedTest
    @MethodSource("provideSetFromDataVectors")
    void setFromDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ContainerStepRunnerFixture.runSteps(vectorCase.steps()));
    }
}
