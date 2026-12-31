/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.data.contract;

public interface CliGrpcConfigContract {

    /**
     * Get the gRPC config that a command boots the gRPC application with.
     *
     * @return the gRPC config
     */
    GrpcConfigContract grpcConfig();
}
