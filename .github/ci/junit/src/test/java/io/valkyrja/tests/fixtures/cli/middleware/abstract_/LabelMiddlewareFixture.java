/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.cli.middleware.abstract_;

import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.contract.InputReceivedMiddlewareContract;
import io.valkyrja.cli.middleware.contract.ProcessExitingMiddlewareContract;
import io.valkyrja.cli.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.cli.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.cli.middleware.contract.RouteNotMatchedMiddlewareContract;
import io.valkyrja.cli.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.cli.middleware.handler.contract.InputReceivedHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.ProcessExitingHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.RouteNotMatchedHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.tests.fixtures.cli.middleware.LabelMiddlewareLogFixture;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A middleware for every Cli stage that records its label, then calls the next middleware. */
public abstract class LabelMiddlewareFixture
        implements InputReceivedMiddlewareContract,
                RouteMatchedMiddlewareContract,
                RouteNotMatchedMiddlewareContract,
                RouteDispatchedMiddlewareContract,
                ThrowableCaughtMiddlewareContract,
                ProcessExitingMiddlewareContract {

    private final String label;

    private final boolean callsNext;

    private final LabelMiddlewareLogFixture log;

    /**
     * @param label The label that the middleware records
     * @param callsNext Whether the middleware calls the next middleware
     * @param log The log that records the label
     */
    protected LabelMiddlewareFixture(
            String label, boolean callsNext, LabelMiddlewareLogFixture log) {
        this.label = label;
        this.callsNext = callsNext;
        this.log = log;
    }

    @Override
    public Object inputReceived(InputContract input, InputReceivedHandlerContract handler) {
        log.record(label);

        return callsNext ? handler.inputReceived(input) : input;
    }

    @Override
    public Object routeMatched(
            InputContract input, RouteContract route, RouteMatchedHandlerContract handler) {
        log.record(label);

        return callsNext ? handler.routeMatched(input, route) : route;
    }

    @Override
    public OutputContract routeNotMatched(
            InputContract input, OutputContract output, RouteNotMatchedHandlerContract handler) {
        log.record(label);

        return callsNext ? handler.routeNotMatched(input, output) : output;
    }

    @Override
    public OutputContract routeDispatched(
            InputContract input,
            OutputContract output,
            RouteContract route,
            RouteDispatchedHandlerContract handler) {
        log.record(label);

        return callsNext ? handler.routeDispatched(input, output, route) : output;
    }

    @Override
    public OutputContract throwableCaught(
            InputContract input,
            @Nullable OutputContract output,
            Throwable throwable,
            ThrowableCaughtHandlerContract handler) {
        log.record(label);

        return callsNext
                ? handler.throwableCaught(input, output, throwable)
                : Objects.requireNonNull(output);
    }

    @Override
    public void processExiting(
            InputContract input, OutputContract output, ProcessExitingHandlerContract handler) {
        log.record(label);

        if (callsNext) {
            handler.processExiting(input, output);
        }
    }
}
