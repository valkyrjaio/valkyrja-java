/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.data.contract.CliHttpConfigContract;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.message.contract.MessageContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.output.factory.contract.OutputFactoryContract;
import io.valkyrja.cli.server.command.HttpListCommand;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.http.routing.data.DynamicRoute;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test the {@link HttpListCommand}. */
final class HttpListCommandTest {

    private OutputFactoryContract outputFactory;
    private RouteCollectionContract collection;

    @BeforeEach
    void setUp() {
        outputFactory = mock(OutputFactoryContract.class);
        lenient().when(outputFactory.createOutput()).thenReturn(new Output());
        collection = mock(RouteCollectionContract.class);
    }

    /** A Cli Http config whose Http application resolves the mocked route collection. */
    private CliHttpConfigContract configWithCollection() {
        Consumer<ApplicationContract> bindCollection =
                app -> app.getContainer().setSingleton(RouteCollectionContract.class, collection);

        return cliHttpConfig(EntryConfigFixture.httpOnPort(8080, bindCollection));
    }

    private static CliHttpConfigContract cliHttpConfig(HttpConfig httpConfig) {
        CliHttpConfigContract config = mock(CliHttpConfigContract.class);
        when(config.httpConfig()).thenReturn(httpConfig);

        return config;
    }

    private static ResponseContract handle(ContainerContract container, RouteContract route) {
        return new EmptyResponse();
    }

    private static boolean hasText(OutputContract output, String text) {
        return output.getMessages().stream().anyMatch(m -> m.getText().contains(text));
    }

    @Test
    void helpReturnsMessage() {
        assertFalse(HttpListCommand.help().getText().isEmpty());
    }

    @Test
    void runWithoutAnHttpConfigReturnsError() {
        var output = new HttpListCommand(null, outputFactory).run();

        assertEquals(ExitCode.ERROR, output.getExitCode());
        assertTrue(hasText(output, "Http is not configured"));
    }

    @Test
    void runBootsTheHttpApplicationAndReadsItsRoutes() {
        // The default Http config declares no route, so the booted Http application's own
        // collection is empty. Reaching that error proves the command read a real Http container.
        var output = new HttpListCommand(cliHttpConfig(new HttpConfig()), outputFactory).run();

        assertEquals(ExitCode.ERROR, output.getExitCode());
        assertTrue(hasText(output, "No routes were found"));
    }

    @Test
    void runWithRoutesListsPathsNamesAndRegex() {
        Map<String, RouteContract> routes = new LinkedHashMap<>();
        routes.put(
                "/users/{id}",
                new DynamicRoute(
                        "/users/{id}",
                        "users.show",
                        "/users/(\\d+)",
                        List.of(),
                        HttpListCommandTest::handle));
        routes.put("/users", new Route("/users", "users.index", HttpListCommandTest::handle));
        routes.put("/about", new Route("/about", "about", HttpListCommandTest::handle));
        when(collection.getAll(RequestMethod.ANY)).thenReturn(routes);

        var output = new HttpListCommand(configWithCollection(), outputFactory).run();

        var paths = List.of("/about", "/users", "/users/{id}");
        assertEquals(
                paths,
                output.getMessages().stream()
                        .map(MessageContract::getText)
                        .filter(paths::contains)
                        .toList());
        assertEquals(ExitCode.SUCCESS, output.getExitCode());
        assertTrue(hasText(output, "/users"));
        assertTrue(hasText(output, "users.index"));
        assertTrue(hasText(output, "/users/(\\d+)"));
    }

    @Test
    void runWithDynamicRouteEmptyRegexOmitsRegexLine() {
        Map<String, RouteContract> routes = new LinkedHashMap<>();
        routes.put(
                "/x", new DynamicRoute("/x", "x.show", "", List.of(), HttpListCommandTest::handle));
        when(collection.getAll(RequestMethod.ANY)).thenReturn(routes);

        var output = new HttpListCommand(configWithCollection(), outputFactory).run();

        assertFalse(hasText(output, "Regex:"));
    }
}
