/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.type;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.type.constant.CastArgument;
import io.valkyrja.type.contract.TypeContract;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

/** An integer type, which the vectors name with the cast type `int`. */
public final class IntTypeFixture implements TypeContract {

    private final int value;

    public IntTypeFixture(int value) {
        this.value = value;
    }

    public static IntTypeFixture make(ContainerContract container, Map<String, Object> arguments) {
        return new IntTypeFixture(
                Integer.parseInt(String.valueOf(arguments.get(CastArgument.VALUE))));
    }

    @Override
    public @Nullable Object asValue() {
        return value;
    }

    @Override
    public @Nullable Object asFlatValue() {
        return value;
    }

    @Override
    public TypeContract modify(UnaryOperator<@Nullable Object> closure) {
        return new IntTypeFixture(Integer.parseInt(String.valueOf(closure.apply(value))));
    }
}
