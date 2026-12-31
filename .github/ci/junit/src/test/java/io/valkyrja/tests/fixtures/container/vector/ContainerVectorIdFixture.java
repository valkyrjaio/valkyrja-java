/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.container.vector;

import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.List;

/** Maps each neutral id of the container vectors to the class that this port keys it by. */
public final class ContainerVectorIdFixture {

    private static final List<String> IDS =
            List.of(
                    "alias-a",
                    "alias-b",
                    "cyclic",
                    "cyclic-alias",
                    "first",
                    "first-alias",
                    "fourth",
                    "kept",
                    "middle",
                    "nothing-declares-this",
                    "outer",
                    "provided",
                    "provided-secondary",
                    "scoped",
                    "second",
                    "second-alias",
                    "service-a",
                    "service-b",
                    "shared",
                    "singleton-a",
                    "singleton-b",
                    "third",
                    "toString",
                    "unknown");

    private ContainerVectorIdFixture() {}

    /** Get the class that keys a neutral id. */
    @SuppressWarnings("unchecked")
    public static Class<Object> toClass(String id) {
        Class<?> type =
                switch (id) {
                    case "alias-a" -> AliasAId.class;
                    case "alias-b" -> AliasBId.class;
                    case "cyclic" -> CyclicId.class;
                    case "cyclic-alias" -> CyclicAliasId.class;
                    case "first" -> FirstId.class;
                    case "first-alias" -> FirstAliasId.class;
                    case "fourth" -> FourthId.class;
                    case "kept" -> KeptId.class;
                    case "middle" -> MiddleId.class;
                    case "nothing-declares-this" -> NothingDeclaresThisId.class;
                    case "outer" -> OuterId.class;
                    case "provided" -> ProvidedId.class;
                    case "provided-secondary" -> ProvidedSecondaryId.class;
                    case "scoped" -> ScopedId.class;
                    case "second" -> SecondId.class;
                    case "second-alias" -> SecondAliasId.class;
                    case "service-a" -> ServiceAId.class;
                    case "service-b" -> ServiceBId.class;
                    case "shared" -> SharedId.class;
                    case "singleton-a" -> SingletonAId.class;
                    case "singleton-b" -> SingletonBId.class;
                    case "third" -> ThirdId.class;
                    case "toString" -> ToStringId.class;
                    case "unknown" -> UnknownId.class;
                    default ->
                            throw new VectorConsumerErrorFixture(
                                    "The container vectors use no id `" + id + "`");
                };

        return (Class<Object>) type;
    }

    /** Get the neutral id of a class that keys one. */
    public static String toId(Class<?> type) {
        for (String id : IDS) {
            if (toClass(id).equals(type)) {
                return id;
            }
        }

        throw new VectorConsumerErrorFixture("No neutral id maps to " + type.getName());
    }

    /** The class that keys the id `alias-a`. */
    public static final class AliasAId {
        private AliasAId() {}
    }

    /** The class that keys the id `alias-b`. */
    public static final class AliasBId {
        private AliasBId() {}
    }

    /** The class that keys the id `cyclic`. */
    public static final class CyclicId {
        private CyclicId() {}
    }

    /** The class that keys the id `cyclic-alias`. */
    public static final class CyclicAliasId {
        private CyclicAliasId() {}
    }

    /** The class that keys the id `first`. */
    public static final class FirstId {
        private FirstId() {}
    }

    /** The class that keys the id `first-alias`. */
    public static final class FirstAliasId {
        private FirstAliasId() {}
    }

    /** The class that keys the id `fourth`. */
    public static final class FourthId {
        private FourthId() {}
    }

    /** The class that keys the id `kept`. */
    public static final class KeptId {
        private KeptId() {}
    }

    /** The class that keys the id `middle`. */
    public static final class MiddleId {
        private MiddleId() {}
    }

    /** The class that keys the id `nothing-declares-this`. */
    public static final class NothingDeclaresThisId {
        private NothingDeclaresThisId() {}
    }

    /** The class that keys the id `outer`. */
    public static final class OuterId {
        private OuterId() {}
    }

    /** The class that keys the id `provided`. */
    public static final class ProvidedId {
        private ProvidedId() {}
    }

    /** The class that keys the id `provided-secondary`. */
    public static final class ProvidedSecondaryId {
        private ProvidedSecondaryId() {}
    }

    /** The class that keys the id `scoped`. */
    public static final class ScopedId {
        private ScopedId() {}
    }

    /** The class that keys the id `second`. */
    public static final class SecondId {
        private SecondId() {}
    }

    /** The class that keys the id `second-alias`. */
    public static final class SecondAliasId {
        private SecondAliasId() {}
    }

    /** The class that keys the id `service-a`. */
    public static final class ServiceAId {
        private ServiceAId() {}
    }

    /** The class that keys the id `service-b`. */
    public static final class ServiceBId {
        private ServiceBId() {}
    }

    /** The class that keys the id `shared`. */
    public static final class SharedId {
        private SharedId() {}
    }

    /** The class that keys the id `singleton-a`. */
    public static final class SingletonAId {
        private SingletonAId() {}
    }

    /** The class that keys the id `singleton-b`. */
    public static final class SingletonBId {
        private SingletonBId() {}
    }

    /** The class that keys the id `third`. */
    public static final class ThirdId {
        private ThirdId() {}
    }

    /** The class that keys the id `toString`. */
    public static final class ToStringId {
        private ToStringId() {}
    }

    /** The class that keys the id `unknown`. */
    public static final class UnknownId {
        private UnknownId() {}
    }
}
