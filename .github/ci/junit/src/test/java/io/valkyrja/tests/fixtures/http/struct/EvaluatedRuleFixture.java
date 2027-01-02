/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.validation.rule.contract.RuleContract;

/** A rule that holds its result. */
public record EvaluatedRuleFixture(boolean isValid) implements RuleContract {}
