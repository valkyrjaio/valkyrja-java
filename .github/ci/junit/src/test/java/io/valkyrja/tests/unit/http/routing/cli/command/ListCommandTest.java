/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.cli.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.factory.contract.OutputFactoryContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.cli.command.ListCommand;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.http.routing.data.DynamicRoute;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test the http routing cli {@link ListCommand}. */
final class ListCommandTest {

    private static final BiFunction<ContainerContract, RouteContract, ResponseContract> HANDLER =
            (container, route) -> new EmptyResponse();

    private OutputFactoryContract outputFactory;
    private RouteCollectionContract collection;

    @BeforeEach
    void setUp() {
        outputFactory = mock(OutputFactoryContract.class);
        lenient().when(outputFactory.createOutput()).thenReturn(new Output());
        collection = mock(RouteCollectionContract.class);
    }

    @Test
    void helpReturnsMessage() {
        assertFalse(ListCommand.help().getText().isEmpty());
    }

    @Test
    void runWithRoutesListsPathsNamesAndRegex() {
        Map<String, RouteContract> routes = new LinkedHashMap<>();
        routes.put("users.index", new Route("/users", "users.index", HANDLER));
        routes.put(
                "users.show",
                new DynamicRoute("/users/{id}", "users.show", "/users/(\\d+)", List.of(), HANDLER));
        when(collection.getAll(RequestMethod.ANY)).thenReturn(routes);

        var output = new ListCommand(collection, outputFactory).run();

        assertTrue(output.getMessages().stream().anyMatch(m -> m.getText().contains("/users")));
        assertTrue(
                output.getMessages().stream().anyMatch(m -> m.getText().contains("users.index")));
        assertTrue(
                output.getMessages().stream().anyMatch(m -> m.getText().contains("/users/(\\d+)")));
    }

    @Test
    void runListsEachRouteThatSharesAPathOnce() {
        var routes = new RouteCollection();
        routes.add(
                new Route("/users", "users.index", HANDLER)
                        .withRequestMethods(RequestMethod.GET, RequestMethod.HEAD));
        routes.add(
                new Route("/users", "users.create", HANDLER)
                        .withRequestMethods(RequestMethod.POST));

        var output = new ListCommand(routes, outputFactory).run();

        for (String name : List.of("users.index", "users.create")) {
            assertEquals(
                    1, output.getMessages().stream().filter(m -> m.getText().equals(name)).count());
        }
    }

    @Test
    void runWithNoRoutesReturnsError() {
        when(collection.getAll(RequestMethod.ANY)).thenReturn(Map.of());

        var output = new ListCommand(collection, outputFactory).run();

        assertEquals(ExitCode.ERROR, output.getExitCode());
    }

    @Test
    void runWithDynamicRouteEmptyRegexOmitsRegexLine() {
        Map<String, RouteContract> routes = new LinkedHashMap<>();
        routes.put("x.show", new DynamicRoute("/x", "x.show", "", List.of(), HANDLER));
        when(collection.getAll(RequestMethod.ANY)).thenReturn(routes);

        var output = new ListCommand(collection, outputFactory).run();

        assertFalse(output.getMessages().stream().anyMatch(m -> m.getText().contains("Regex:")));
    }
}
