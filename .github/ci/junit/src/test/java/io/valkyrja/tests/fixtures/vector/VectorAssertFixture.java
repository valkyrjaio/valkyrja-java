/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assumptions;

/** Runs vector cases against this port's code and compares the projection with the case. */
public final class VectorAssertFixture {

    private static final String PROJECT_PACKAGE = "io.valkyrja.";

    private static final String TESTS_PACKAGE = "io.valkyrja.tests.";

    private VectorAssertFixture() {}

    /**
     * Run one vector case against code that calls this port and projects the result.
     *
     * @param vectorCase The case, as VectorLoaderFixture.provide() returns it
     * @param run Calls the code with the input, and returns the projected result
     */
    public static void assertVector(VectorCaseFixture vectorCase, VectorRunFixture run)
            throws Exception {
        if (vectorCase.declared()) {
            assertVectorCase(vectorCase, run);

            return;
        }

        // A component that parity.json does not declare is a gap: its failures are reported, not
        // failed.
        try {
            assertVectorCase(vectorCase, run);
        } catch (Throwable throwable) {
            Assumptions.abort(
                    "Gap: parity.json does not declare this component. " + throwable.getMessage());
        }
    }

    /**
     * Run each step of a sequence on one object, and get the result of each step.
     *
     * @param steps The steps of the case
     * @param step Makes the call that one step names, and projects its result
     */
    public static List<@Nullable Object> runVectorSteps(
            List<Map<String, @Nullable Object>> steps, VectorStepFixture step) throws Exception {
        List<@Nullable Object> results = new ArrayList<>();
        int last = steps.size() - 1;

        for (int index = 0; index < steps.size(); index++) {
            Map<String, @Nullable Object> current = steps.get(index);
            String call = String.valueOf(current.get("call"));
            List<@Nullable Object> args = new ArrayList<>();

            if (current.get("args") instanceof List<?> list) {
                args.addAll(list);
            }

            try {
                results.add(step.call(call, args));
            } catch (Exception exception) {
                // A throws or fails case applies to the last step only, so an earlier throw is a
                // failure of its own.
                if (index == last) {
                    throw exception;
                }

                throw new VectorConsumerErrorFixture(
                        "Step "
                                + index
                                + " `"
                                + call
                                + "` threw "
                                + exception.getClass().getSimpleName()
                                + " before the last step: "
                                + exception.getMessage(),
                        exception);
            }
        }

        return results;
    }

    /** Fail the test for a step that the consumer does not know how to call. */
    public static VectorConsumerErrorFixture unknownStep(String call) {
        return new VectorConsumerErrorFixture("The test does not call the step `" + call + "`");
    }

    /** Run one vector case, and fail when the result differs from the case. */
    private static void assertVectorCase(VectorCaseFixture vectorCase, VectorRunFixture run)
            throws Exception {
        Object input = vectorCase.input();
        String throwsName = vectorCase.throwsName();

        if (throwsName != null) {
            try {
                run.run(input);
            } catch (Exception exception) {
                assertEquals(
                        throwsName,
                        exception.getClass().getSimpleName(),
                        "The operation threw the wrong throwable: " + exception.getMessage());

                return;
            }

            fail("Expected `" + throwsName + "`, and the operation did not throw");
        }

        if (vectorCase.fails()) {
            Object result;

            try {
                result = run.run(input);
            } catch (Exception exception) {
                assertFalse(
                        isConsumerError(exception),
                        "The test itself failed, not the operation: " + exception.getMessage());

                return;
            }

            fail("Expected the operation to fail, and it returned " + result);
        }

        Object expected = vectorCase.expect();
        Object actual = run.run(input);

        if (vectorCase.subset()) {
            actual = subsetOf(expected, actual);
        }

        assertEquals(normalize(expected), normalize(actual));
    }

    /** Report whether an exception comes from the test rather than from the operation. */
    private static boolean isConsumerError(Exception exception) {
        if (exception instanceof VectorConsumerErrorFixture) {
            return true;
        }

        // The first frame in this project decides: the framework is the operation failing, and the
        // tests are a defect of the test, even when the JDK threw on the test's behalf.
        for (StackTraceElement frame : exception.getStackTrace()) {
            if (frame.getClassName().startsWith(PROJECT_PACKAGE)) {
                return frame.getClassName().startsWith(TESTS_PACKAGE);
            }
        }

        return false;
    }

    /** Keep only the keys of the actual result that the expected result lists. */
    private static @Nullable Object subsetOf(@Nullable Object expected, @Nullable Object actual) {
        // A list and an empty map compare in full, so an extra element or key still fails.
        if (!(expected instanceof Map<?, ?> expectedMap)
                || !(actual instanceof Map<?, ?> actualMap)
                || expectedMap.isEmpty()) {
            return actual;
        }

        Map<String, @Nullable Object> subset = new TreeMap<>();

        for (Map.Entry<?, ?> entry : expectedMap.entrySet()) {
            if (actualMap.containsKey(entry.getKey())) {
                subset.put(
                        String.valueOf(entry.getKey()),
                        subsetOf(entry.getValue(), actualMap.get(entry.getKey())));
            }
        }

        return subset;
    }

    /**
     * Turn a value into neutral data that compares equal regardless of map order and of the Java
     * type of a number.
     */
    private static @Nullable Object normalize(@Nullable Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, @Nullable Object> sorted = new TreeMap<>();

            for (Map.Entry<?, ?> entry : map.entrySet()) {
                sorted.put(String.valueOf(entry.getKey()), normalize(entry.getValue()));
            }

            return sorted;
        }

        if (value instanceof List<?> list) {
            List<@Nullable Object> items = new ArrayList<>();

            for (Object item : list) {
                items.add(normalize(item));
            }

            return items;
        }

        if (value instanceof Number number) {
            return normalizeNumber(number);
        }

        return value;
    }

    /** Turn a number into a long when it holds an integer, and into a double otherwise. */
    private static Number normalizeNumber(Number number) {
        if (number instanceof Byte
                || number instanceof Short
                || number instanceof Integer
                || number instanceof Long) {
            return number.longValue();
        }

        if (number instanceof BigInteger || number instanceof BigDecimal) {
            return new BigDecimal(number.toString()).stripTrailingZeros();
        }

        return number.doubleValue();
    }
}
