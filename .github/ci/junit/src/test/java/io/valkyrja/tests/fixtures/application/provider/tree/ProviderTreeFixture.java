/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.provider.tree;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.tests.fixtures.application.provider.tree.abstract_.TreeComponentProviderFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** The provider tree of the application vectors, read from its fixture file. */
public final class ProviderTreeFixture {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String COMPONENT_PROVIDER_SUFFIX = "ComponentProvider";

    private final Map<?, ?> componentProviders;

    private ProviderTreeFixture(Map<?, ?> componentProviders) {
        this.componentProviders = componentProviders;
    }

    /** Read the provider tree from the path of a fixture copy. */
    public static ProviderTreeFixture fromPath(String path) {
        try {
            Map<?, ?> tree = MAPPER.readValue(Path.of(path).toFile(), Map.class);

            if (!(tree.get("componentProviders") instanceof Map<?, ?> providers)) {
                throw new VectorConsumerErrorFixture("The tree " + path + " has no providers");
            }

            return new ProviderTreeFixture(providers);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read the provider tree " + path, exception);
        }
    }

    /**
     * Read the providers that a vector input names, from the tree that the input names. An empty
     * list needs no tree.
     */
    public static List<ComponentProviderContract> providersOf(Map<String, @Nullable Object> input) {
        if (!(input.get("providers") instanceof List<?>)) {
            throw new VectorConsumerErrorFixture("The input `providers` is not a list");
        }

        List<String> ids = strings(input.get("providers"));

        if (ids.isEmpty()) {
            return List.of();
        }

        if (!(input.get("tree") instanceof String path)) {
            throw new VectorConsumerErrorFixture("The input names providers and no tree");
        }

        return fromPath(path).providers(ids);
    }

    /** Get the neutral id of a provider: its tree id, or the kebab-case component name. */
    public static String idOf(Object provider) {
        return switch (provider) {
            case TreeComponentProviderFixture tree -> tree.id();
            case TreeServiceProviderFixture leaf -> leaf.id();
            case TreeListenerProviderFixture leaf -> leaf.id();
            case TreeCliRouteProviderFixture leaf -> leaf.id();
            case TreeHttpRouteProviderFixture leaf -> leaf.id();
            case TreeGrpcRouteProviderFixture leaf -> leaf.id();
            default -> {
                String name = provider.getClass().getSimpleName();

                if (name.endsWith(COMPONENT_PROVIDER_SUFFIX)) {
                    name = name.substring(0, name.length() - COMPONENT_PROVIDER_SUFFIX.length());
                }

                yield kebab(name);
            }
        };
    }

    /** Get the neutral id of each provider, in order. */
    public static List<String> idsOf(List<?> providers) {
        return providers.stream().map(ProviderTreeFixture::idOf).toList();
    }

    /** Write a class name in kebab case. */
    public static String kebab(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT);
    }

    /** Construct the component provider of each tree id, in order. */
    public List<ComponentProviderContract> providers(List<String> ids) {
        List<ComponentProviderContract> providers = new ArrayList<>();

        for (String id : ids) {
            providers.add(create(id, this));
        }

        return providers;
    }

    /** Get one list of a tree provider, such as its components or its container providers. */
    public List<String> list(String id, String kind) {
        if (!(componentProviders.get(id) instanceof Map<?, ?> provider)) {
            throw new VectorConsumerErrorFixture("The tree has no provider `" + id + "`");
        }

        return strings(provider.get(kind));
    }

    private static List<String> strings(@Nullable Object value) {
        List<String> strings = new ArrayList<>();

        if (value instanceof List<?> list) {
            for (Object item : list) {
                strings.add(String.valueOf(item));
            }
        }

        return strings;
    }

    /**
     * Construct the provider of one tree id. Each id gets its own class, because the walk compares
     * the providers on the current path by class.
     */
    private static ComponentProviderContract create(String id, ProviderTreeFixture tree) {
        return switch (id) {
            case "root" -> new TreeComponentProviderFixture(id, tree) {};
            case "cli-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "http-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "event-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "cli-route-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "http-route-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "queue-route-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "grpc-route-component" -> new TreeComponentProviderFixture(id, tree) {};
            case "deep" -> new TreeComponentProviderFixture(id, tree) {};
            case "shared-a" -> new TreeComponentProviderFixture(id, tree) {};
            case "shared-b" -> new TreeComponentProviderFixture(id, tree) {};
            case "shared-leaf" -> new TreeComponentProviderFixture(id, tree) {};
            case "cycle-a" -> new TreeComponentProviderFixture(id, tree) {};
            case "cycle-b" -> new TreeComponentProviderFixture(id, tree) {};
            case "self-cycle" -> new TreeComponentProviderFixture(id, tree) {};
            case "duplicate-leaf-a" -> new TreeComponentProviderFixture(id, tree) {};
            case "duplicate-leaf-b" -> new TreeComponentProviderFixture(id, tree) {};
            default ->
                    throw new VectorConsumerErrorFixture("The tree has no provider `" + id + "`");
        };
    }
}
