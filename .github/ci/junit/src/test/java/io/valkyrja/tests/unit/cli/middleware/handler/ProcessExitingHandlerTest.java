/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;

import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.handler.ProcessExitingHandler;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.cli.middleware.LabelMiddlewareLogFixture;
import io.valkyrja.tests.fixtures.cli.middleware.PassThroughMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ProcessExitingHandler}. */
final class ProcessExitingHandlerTest {

    @Test
    void runsWithAndWithoutMiddleware() {
        var container = new Container();
        container.setSingleton(
                PassThroughMiddlewareFixture.class, new PassThroughMiddlewareFixture());

        assertDoesNotThrow(
                () ->
                        new ProcessExitingHandler(new Container())
                                .processExiting(
                                        mock(InputContract.class), mock(OutputContract.class)));
        assertDoesNotThrow(
                () ->
                        new ProcessExitingHandler(container, PassThroughMiddlewareFixture.class)
                                .processExiting(
                                        mock(InputContract.class), mock(OutputContract.class)));
    }

    static Stream<Named<VectorCaseFixture>> provideProcessExitingVectors() {
        return VectorLoaderFixture.provide(
                "cli.middleware.handler.process-exiting-handler.process-exiting");
    }

    @ParameterizedTest
    @MethodSource("provideProcessExitingVectors")
    void processExitingVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    LabelMiddlewareLogFixture log = new LabelMiddlewareLogFixture();
                    ProcessExitingHandler handler =
                            new ProcessExitingHandler(
                                    log.createContainer(),
                                    LabelMiddlewareLogFixture.classArrayOf(map.get("middleware")));

                    handler.add(LabelMiddlewareLogFixture.classArrayOf(map.get("added")));
                    handler.processExiting(new Input(), new Output());

                    return log.getLabels();
                });
    }
}
