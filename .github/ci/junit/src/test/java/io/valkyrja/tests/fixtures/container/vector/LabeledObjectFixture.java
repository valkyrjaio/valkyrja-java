/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.container.vector;

/** An object a container vector resolves, known by the label that the vector gives it. */
public final class LabeledObjectFixture {

    private final String label;

    public LabeledObjectFixture(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
