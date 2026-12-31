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
import io.valkyrja.cli.middleware.handler.InputReceivedHandler;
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

/** Test the {@link InputReceivedHandler}. */
final class InputReceivedHandlerTest {

    @Test
    void returnsInputWithoutMiddleware() {
        var input = mock(InputContract.class);

        assertSame(input, new InputReceivedHandler(new Container()).inputReceived(input));
    }

    @Test
    void runsMiddlewareChain() {
        var container = new Container();
        container.setSingleton(
                PassThroughMiddlewareFixture.class, new PassThroughMiddlewareFixture());
        var input = mock(InputContract.class);

        assertSame(
                input,
                new InputReceivedHandler(container, PassThroughMiddlewareFixture.class)
                        .inputReceived(input));
    }

    static Stream<Named<VectorCaseFixture>> provideInputReceivedVectors() {
        return VectorLoaderFixture.provide(
                "cli.middleware.handler.input-received-handler.input-received");
    }

    @ParameterizedTest
    @MethodSource("provideInputReceivedVectors")
    void inputReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    LabelMiddlewareLogFixture log = new LabelMiddlewareLogFixture();
                    InputReceivedHandler handler =
                            new InputReceivedHandler(
                                    log.createContainer(),
                                    LabelMiddlewareLogFixture.classArrayOf(map.get("middleware")));

                    handler.add(LabelMiddlewareLogFixture.classArrayOf(map.get("added")));
                    handler.inputReceived(new Input());

                    return log.getLabels();
                });
    }
}
