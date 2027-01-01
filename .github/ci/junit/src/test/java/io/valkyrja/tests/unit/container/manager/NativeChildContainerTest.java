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
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.NativeChildContainer;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.throwable.exception.ContainerCyclicAliasException;
import io.valkyrja.container.throwable.exception.ContainerInvalidReferenceException;
import io.valkyrja.container.throwable.exception.abstract_.ContainerInvalidArgumentException;
import io.valkyrja.tests.fixtures.container.ServiceFixture;
import io.valkyrja.tests.fixtures.container.SingletonFixture;
import io.valkyrja.tests.fixtures.container.provider.BindingProviderFixture;
import io.valkyrja.tests.fixtures.container.provider.ProvidedFixture;
import io.valkyrja.tests.fixtures.container.provider.PublishingProviderFixture;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Per-request child container with child-first reads and parent fallback via field access. */
final class NativeChildContainerTest {

    private Container parent;
    private NativeChildContainer child;

    @SuppressWarnings("unchecked")
    private static <T> Class<T> raw(Class<?> type) {
        return (Class<T>) type;
    }

    @BeforeEach
    void setUp() {
        parent = new Container();
        child = new NativeChildContainer(parent);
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

        assertTrue(child.isSingletonBinding(SingletonFixture.class));
        assertTrue(child.isSingleton(SingletonFixture.class));
        assertFalse(child.isSingletonInstance(SingletonFixture.class));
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

        assertTrue(child.has(ProvidedFixture.class));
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

        var instance = child.getSingleton(SingletonFixture.class);

        assertInstanceOf(SingletonFixture.class, instance);
        assertSame(instance, child.getSingleton(SingletonFixture.class));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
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

        var childInstance = child.getSingleton(SingletonFixture.class);

        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
        assertNotNull(childInstance);
    }

    @Test
    void getServiceFromParentPassesChildAsContainer() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);

        var instance = child.getService(ServiceFixture.class, Map.of());

        assertInstanceOf(ServiceFixture.class, instance);
        assertSame(child, instance.getContainer());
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
    void parentStateUnchangedAfterChildOperations() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.register(new BindingProviderFixture());

        var aliasesBefore = parent.getData().aliases();
        var servicesBefore = parent.getData().services();
        var singletonsBefore = parent.getData().singletons();
        var singletonInstanceBefore = parent.isSingletonInstance(SingletonFixture.class);
        var providedPublishedBefore = parent.isPublished(ProvidedFixture.class);

        child.get(ServiceFixture.class);
        child.getService(ServiceFixture.class, Map.of());
        child.getAliased(CharSequence.class, Map.of());
        child.getSingleton(SingletonFixture.class);
        child.get(ProvidedFixture.class);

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

        assertTrue(child.has(ProvidedFixture.class));
        assertInstanceOf(ProvidedFixture.class, child.get(ProvidedFixture.class));
        assertFalse(parent.isPublished(ProvidedFixture.class));
    }

    @Test
    void unknownTypeThrows() {
        // Nothing registered in child or parent — exercises the neither-has-it null paths.
        assertFalse(child.has(SingletonFixture.class));
        assertThrows(
                ContainerInvalidReferenceException.class, () -> child.get(SingletonFixture.class));
    }

    @Test
    void publishUnknownIsNoOp() {
        child.publish(SingletonFixture.class);

        assertFalse(child.isPublished(SingletonFixture.class));
    }

    @Test
    void resolvesSingletonFromParentAndCaches() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        var freshChild = new NativeChildContainer(parent);

        assertNotNull(freshChild.getSingleton(SingletonFixture.class));
    }

    @Test
    void resolvesAliasFromParentThenChild() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        var freshChild = new NativeChildContainer(parent);
        assertNotNull(freshChild.get(CharSequence.class));

        freshChild.bind(ServiceFixture.class, ServiceFixture::make);
        freshChild.bindAlias(Runnable.class, raw(ServiceFixture.class));
        assertNotNull(freshChild.get(Runnable.class));
    }

    @Test
    void getSingletonThrowsWhenNeitherBound() {
        // Neither child nor parent has the singleton binding → null path, then a failing lookup.
        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> child.getSingleton(SingletonFixture.class));
    }

    @Test
    void getSingletonWithNullParentFactoryThrows() {
        parent.bindSingleton(SingletonFixture.class, (c, a) -> null);

        assertThrows(
                ContainerInvalidArgumentException.class,
                () -> child.getSingleton(SingletonFixture.class));
    }

    @Test
    void providerFromChildPublishesOnlyOnce() {
        child.register(new BindingProviderFixture());
        // Resolve twice — the second resolution finds the provider already published.
        assertInstanceOf(ProvidedFixture.class, child.get(ProvidedFixture.class));
        assertInstanceOf(ProvidedFixture.class, child.get(ProvidedFixture.class));
    }

    @Test
    void getSingletonFromChildBinding() {
        child.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        // Child has its own singleton binding → creates and caches without consulting the parent.
        assertInstanceOf(SingletonFixture.class, child.getSingleton(SingletonFixture.class));
    }

    @Test
    void getAliasedIdReadsTheChildThenTheParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));

        assertEquals(ServiceFixture.class, child.getAliasedId(CharSequence.class));
        assertNull(child.getAliasedId(Runnable.class));

        child.bindAlias(Runnable.class, raw(SingletonFixture.class));

        assertEquals(SingletonFixture.class, child.getAliasedId(Runnable.class));
    }

    @Test
    void isDeferredReadsTheChildThenTheParent() {
        parent.register(new BindingProviderFixture());

        assertTrue(child.isDeferred(ProvidedFixture.class));
        assertFalse(child.isDeferred(ServiceFixture.class));

        child.register(new BindingProviderFixture());

        // The child's own callback answers before the parent is asked
        assertTrue(child.isDeferred(ProvidedFixture.class));
    }

    @Test
    void snapshotChildResolvesAnUnbuiltParentSingletonItself() {
        // Boot: two singletons on the parent, one resolved before any child exists
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindSingleton(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        Object shared = parent.getSingleton(SingletonFixture.class);

        // The request loop begins from one snapshot
        child = new NativeChildContainer(parent);

        // The resolved one is shared, and the unresolved one is the child's own
        assertSame(shared, child.get(SingletonFixture.class, Map.of()));
        assertInstanceOf(ServiceFixture.class, child.get(ServiceFixture.class, Map.of()));
        assertFalse(parent.isSingletonInstance(ServiceFixture.class));

        // The alias reaches the same copy, so the request holds one instance of it
        assertSame(
                child.get(ServiceFixture.class, Map.of()), child.get(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(ServiceFixture.class));
    }

    @Test
    void getAliasedReusesAParentSingletonTheParentAlreadyBuilt() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        Object shared = parent.getSingleton(SingletonFixture.class);
        child = new NativeChildContainer(parent);

        // The parent holds the instance, so the alias reaches it rather than rebuilding
        assertSame(shared, child.get(Runnable.class, Map.of()));
    }

    @Test
    void getAliasedPublishesADeferredParentTargetInTheChild() {
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));

        // The child holds the same callback, so it publishes into itself
        Object fromId = child.get(ProvidedFixture.class, Map.of());
        Object fromAlias = child.get(CharSequence.class, Map.of());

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

        assertInstanceOf(SingletonFixture.class, child.getAliased(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(Runnable.class));
    }

    @Test
    void aChainOntoAnUnbuiltParentSingletonResolvesInTheChild() {
        // outer → middle → the singleton, none of it built in the parent
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        child = new NativeChildContainer(parent);

        Object instance = child.get(CharSequence.class, Map.of());

        assertInstanceOf(SingletonFixture.class, instance);
        assertSame(instance, child.get(SingletonFixture.class, Map.of()));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getAliasedReusesAParentTargetTheParentAlreadyPublished() {
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        // The parent publishes at boot, so the request reuses what it holds
        Object shared = parent.get(ProvidedFixture.class, Map.of());

        assertSame(shared, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedStopsAtAParentServiceInTheChain() {
        // The parent answers Runnable as a service, so it never reaches the rest
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        parent.bind(raw(Runnable.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(SingletonFixture.class));
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        assertInstanceOf(ServiceFixture.class, child.getAliased(CharSequence.class, Map.of()));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void isSingletonBindingReadsTheChildThenTheParent() {
        parent.bindSingleton(SingletonFixture.class, SingletonFixture::make);
        child.bindSingleton(ServiceFixture.class, ServiceFixture::make);

        assertTrue(child.isSingletonBinding(ServiceFixture.class));
        assertTrue(child.isSingletonBinding(SingletonFixture.class));
        assertFalse(child.isSingletonBinding(Runnable.class));
    }

    @Test
    void getAliasedStopsAtADeferredHopInTheChain() {
        // The parent publishes before it reads any map, so it stops at the deferred hop
        parent.register(new PublishingProviderFixture());
        parent.bindAlias(CharSequence.class, raw(ProvidedFixture.class));
        parent.bindAlias(ProvidedFixture.class, raw(ServiceFixture.class));
        parent.bind(ServiceFixture.class, ServiceFixture::make);

        // The child holds the same callback, so it publishes into itself
        Object fromId = child.get(ProvidedFixture.class, Map.of());

        assertSame(fromId, child.getAliased(CharSequence.class, Map.of()));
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

        assertSame(shared, child.getAliased(CharSequence.class, Map.of()));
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

        assertInstanceOf(SingletonFixture.class, child.getAliased(CharSequence.class, Map.of()));
        // The walk reaches the unbuilt singleton, so the child builds it
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void setFromDataRejectsAChainThatReturnsThroughTheParent() {
        parent.bindAlias(CharSequence.class, raw(Runnable.class));
        var data =
                new ContainerData(
                        Map.of(Runnable.class, CharSequence.class), Map.of(), Map.of(), Map.of());

        assertThrows(ContainerCyclicAliasException.class, () -> child.setFromData(data));
    }

    @Test
    void getAliasedTakesTheParentInstanceExitBeforeTheMarkerRead() {
        parent.bindSingleton(raw(SingletonFixture.class), SingletonFixture::make);
        Object shared = parent.getSingleton(raw(SingletonFixture.class));
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        var scoped = new SingletonFixture();
        child.setSingleton(raw(SingletonFixture.class), scoped);

        // This class reads the parent's marker, so only the parent's instance keeps the
        // alias there
        assertSame(shared, child.getAliased(CharSequence.class, Map.of()));
        assertNotSame(scoped, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedAnswersFromTheParentWhenTheChildHoldsTheTarget() {
        var shared = new SingletonFixture();
        var scoped = new SingletonFixture();
        parent.setSingleton(SingletonFixture.class, shared);
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        child.setSingleton(SingletonFixture.class, scoped);

        // The alias belongs to the parent, so the parent answers it from its own maps
        assertSame(shared, child.getAliased(CharSequence.class, Map.of()));
        assertSame(scoped, child.get(SingletonFixture.class, Map.of()));
    }

    @Test
    void getAliasedThrowsWhenOnlyTheChildHoldsTheTarget() {
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        child.setSingleton(SingletonFixture.class, new SingletonFixture());

        // The parent reads none of the child's maps, so it has nothing to answer with
        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void onlyAParentDeclaredAliasRunsTheFactoryInTheParent() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        child.bindAlias(Runnable.class, raw(ServiceFixture.class));

        Object fromParentAlias = child.getAliased(CharSequence.class, Map.of());
        Object fromChildAlias = child.getAliased(Runnable.class, Map.of());

        assertSame(parent, ((ServiceFixture) fromParentAlias).getContainer());
        assertSame(child, ((ServiceFixture) fromChildAlias).getContainer());
        assertSame(child, child.getService(ServiceFixture.class, Map.of()).getContainer());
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
        child.bindAlias(Runnable.class, raw(CharSequence.class));
        // The parent closes the chain after the child was built
        parent.bindAlias(CharSequence.class, raw(Runnable.class));

        var throwable =
                assertThrows(
                        ContainerCyclicAliasException.class,
                        () -> child.get(CharSequence.class, Map.of()));

        assertEquals(
                "Alias `java.lang.CharSequence` cannot reach `java.lang.Runnable`, because the"
                        + " chain from `java.lang.Runnable` returns to `java.lang.CharSequence`.",
                throwable.getMessage());
    }

    @Test
    void getAliasedReportsAMissingReferenceForACycleANestedParentHolds() {
        // This class reads the parent's own map, so a grandparent's aliases stay invisible
        var grandparent = new Container();
        var middle = new NativeChildContainer(grandparent);
        middle.bindAlias(Runnable.class, raw(CharSequence.class));
        grandparent.bindAlias(CharSequence.class, raw(Runnable.class));
        var localChild = new NativeChildContainer(middle);

        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> localChild.get(CharSequence.class, Map.of()));
    }

    @Test
    void getSingletonKeepsTheInstanceAFactoryRegisteredForItsOwnId() {
        var published = new SingletonFixture();
        child.bindSingleton(
                raw(Runnable.class),
                (c, a) -> {
                    c.setSingleton(raw(Runnable.class), published);

                    return SingletonFixture.make(c, a);
                });

        // The factory put one in the map, so that is the one every reader gets
        assertSame(published, child.getSingleton(Runnable.class));
    }

    @Test
    void getSingletonLeavesOneObjectForTheTwoContainers() {
        var registered = new SingletonFixture();
        parent.bindSingleton(
                SingletonFixture.class,
                (c, a) -> {
                    c.setSingleton(SingletonFixture.class, registered);

                    return new SingletonFixture();
                });

        // This class runs the parent's factory with the child, so the registration
        // lands in the child and the parent holds no instance
        var fromChild = child.getSingleton(SingletonFixture.class);

        assertSame(registered, fromChild);
        assertSame(fromChild, child.getSingleton(SingletonFixture.class));
        assertFalse(parent.isSingletonInstance(SingletonFixture.class));
    }

    @Test
    void getAliasedKeepsAParentBindingWhenTheChildShadowsItWithASingleton() {
        parent.bind(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        child.bindSingleton(raw(ServiceFixture.class), SingletonFixture::make);

        // The parent would build its own binding, so the alias stays with the parent
        assertInstanceOf(ServiceFixture.class, child.getAliased(CharSequence.class, Map.of()));
        assertInstanceOf(SingletonFixture.class, child.get(ServiceFixture.class, Map.of()));
    }

    @Test
    void getAliasedThrowsWhenOnlyTheChildBindsTheTarget() {
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        child.bindSingleton(SingletonFixture.class, SingletonFixture::make);

        // The parent declares the alias and holds no target, so it has nothing to answer
        assertThrows(
                ContainerInvalidReferenceException.class,
                () -> child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedAnswersAFactoryThatRegisteredItsOwnIdWhileItRan() {
        parent.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    var instance = new SingletonFixture();
                    // Register first, the way a factory breaks a chain that returns to it
                    container.setSingleton(raw(SingletonFixture.class), instance);
                    container.get(CharSequence.class, Map.of());

                    return instance;
                });
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));

        // This class runs the parent factory with the child, so the re-entry reaches here
        assertInstanceOf(SingletonFixture.class, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedThrowsForAChainAFactoryCloses() {
        // The factory registers nothing for its own id, so the chain returns to it
        parent.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(CharSequence.class, Map.of());

                    return new SingletonFixture();
                });
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedThrowsForAChainAFactoryClosesAfterANestedAliasReturned() {
        // The nested alias returns first, so only a release that waits for the outer
        // resolution leaves the target in flight for the re-entry
        parent.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(Runnable.class, Map.of());
                    container.get(CharSequence.class, Map.of());

                    return new SingletonFixture();
                });
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        parent.bindSingleton(raw(ServiceFixture.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));

        assertThrows(
                ContainerCyclicAliasException.class,
                () -> child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedHoldsTheOuterTargetWhileANestedAliasResolves() {
        // The second alias resolves inside the first, so the guard holds two targets
        parent.bindSingleton(
                raw(SingletonFixture.class),
                (container, arguments) -> {
                    container.get(Runnable.class, Map.of());

                    return new SingletonFixture();
                });
        parent.bindAlias(CharSequence.class, raw(SingletonFixture.class));
        parent.bindSingleton(raw(ServiceFixture.class), ServiceFixture::make);
        parent.bindAlias(Runnable.class, raw(ServiceFixture.class));

        // The nested target leaves the outer one in flight, so neither chain reads the other
        assertInstanceOf(SingletonFixture.class, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void getAliasedReachesTheChildBindingWhenTheParentNeverBuiltTheSingleton() {
        parent.bindSingleton(ServiceFixture.class, ServiceFixture::make);
        parent.bindAlias(CharSequence.class, raw(ServiceFixture.class));
        child.bind(raw(ServiceFixture.class), (c, a) -> new SingletonFixture());

        // The parent's marker is the child's too, so the child's own binding answers
        assertInstanceOf(SingletonFixture.class, child.getAliased(CharSequence.class, Map.of()));
    }

    @Test
    void anIdThatTheParentPublishedIsNotDeferredInTheChild() {
        parent.register(new BindingProviderFixture());

        parent.publish(ProvidedFixture.class);

        assertFalse(child.isDeferred(ProvidedFixture.class));
    }

    @Test
    void anIdThatTheChildPublishedStaysDeferredInTheParent() {
        parent.register(new BindingProviderFixture());

        child.publish(ProvidedFixture.class);

        assertFalse(child.isDeferred(ProvidedFixture.class));
        assertTrue(parent.isDeferred(ProvidedFixture.class));
    }
}
