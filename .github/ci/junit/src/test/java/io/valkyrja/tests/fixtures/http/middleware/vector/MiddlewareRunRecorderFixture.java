/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.middleware.vector;

import java.util.ArrayList;
import java.util.List;

/** Records the names of the vector middleware fixtures in the order they ran. */
public final class MiddlewareRunRecorderFixture {

    private final List<String> ran = new ArrayList<>();

    /** Record a middleware as the next one to run. */
    public void record(String name) {
        ran.add(name);
    }

    /** Get the names of the middleware that ran, in order. */
    public List<String> getRan() {
        return List.copyOf(ran);
    }
}
