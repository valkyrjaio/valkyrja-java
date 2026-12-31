/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.handler.ThrowableCaughtHandler;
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

/** Test the {@link ThrowableCaughtHandler}. */
final class ThrowableCaughtHandlerTest {

    @Test
    void returnsOutputWithoutMiddleware() {
        var output = mock(OutputContract.class);

        assertSame(
                output,
                new ThrowableCaughtHandler(new Container())
                        .throwableCaught(
                                mock(InputContract.class), output, new RuntimeException("x")));
    }

    @Test
    void runsMiddlewareChain() {
        var container = new Container();
        container.setSingleton(
                PassThroughMiddlewareFixture.class, new PassThroughMiddlewareFixture());
        var output = mock(OutputContract.class);

        assertSame(
                output,
                new ThrowableCaughtHandler(container, PassThroughMiddlewareFixture.class)
                        .throwableCaught(
                                mock(InputContract.class), output, new RuntimeException("x")));
    }

    static Stream<Named<VectorCaseFixture>> provideThrowableCaughtVectors() {
        return VectorLoaderFixture.provide(
                "cli.middleware.handler.throwable-caught-handler.throwable-caught");
    }

    @ParameterizedTest
    @MethodSource("provideThrowableCaughtVectors")
    void throwableCaughtVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    LabelMiddlewareLogFixture log = new LabelMiddlewareLogFixture();
                    ThrowableCaughtHandler handler =
                            new ThrowableCaughtHandler(
                                    log.createContainer(),
                                    LabelMiddlewareLogFixture.classArrayOf(map.get("middleware")));

                    handler.add(LabelMiddlewareLogFixture.classArrayOf(map.get("added")));
                    handler.throwableCaught(
                            new Input(), new Output(), new IllegalStateException("caught"));

                    return log.getLabels();
                });
    }
}
