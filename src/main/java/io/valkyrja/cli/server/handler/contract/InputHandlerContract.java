/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.server.handler.contract;

import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.contract.OutputContract;

public interface InputHandlerContract {

    OutputContract handle(InputContract input);

    /**
     * Run the process exiting middleware with the input that was dispatched, or with the given
     * input when nothing was dispatched.
     *
     * @param input the input that arrived
     * @param output the output of the command
     */
    void exit(InputContract input, OutputContract output);

    void run(InputContract input);
}
