/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.vector;

import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class ParityTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

    private static final VectorParity PARITY = ForsetiFixture.getParity();

    private static final List<String> CONSUMED =
            PARITY.getConsumedOperations(Path.of("../junit/src/test/java"));

    static List<String> provideKnownComponents() {
        return ForsetiFixture.getLoader().getKnownComponents();
    }

    @Test
    void theCheckoutIsAtThePinnedRevision() {
        REPORTER.assertOutcome(PARITY.pinnedRevision());
    }

    @Test
    void theManifestDeclaresOnlyKnownComponents() {
        REPORTER.assertOutcome(PARITY.knownComponents());
    }

    @Test
    void theManifestDeclaresOnlyKnownAdapters() {
        REPORTER.assertOutcome(PARITY.knownAdapters());
    }

    @ParameterizedTest
    @MethodSource("provideKnownComponents")
    void everyOperationHasAConsumer(String component) {
        REPORTER.assertOutcome(PARITY.consumers(component, CONSUMED));
    }
}
