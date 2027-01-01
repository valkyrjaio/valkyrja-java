/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.routing.constant;

public abstract class Regex {

    public static final String PATH = "\\/";
    public static final String ANY = ".*";
    public static final String NUM = "\\d+";

    public static final String ID = NUM;

    public static final String SLUG = "[a-zA-Z0-9-]+";

    public static final String UUID =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}";
    public static final String UUID_V1 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-1[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V3 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-3[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V4 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-4[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V5 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-5[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V6 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-6[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V7 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-7[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
    public static final String UUID_V8 =
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-8[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";

    // Crockford's base 32 has no letter I, L, O or U.
    protected static final String BASE_32_PART = "[0-9A-HJKMNP-TV-Za-hjkmnp-tv-z]";

    public static final String ULID = "[0-7]" + BASE_32_PART + "{25}";

    // This pattern accepts each length with each version. Only a version pattern pairs the two.
    public static final String VLID =
            "[0-7]"
                    + BASE_32_PART
                    + "{12}[1-4]"
                    + BASE_32_PART
                    + "{4}(?:"
                    + BASE_32_PART
                    + "{4}){0,3}";
    public static final String VLID_V1 = "[0-7]" + BASE_32_PART + "{12}1" + BASE_32_PART + "{12}";
    public static final String VLID_V2 = "[0-7]" + BASE_32_PART + "{12}2" + BASE_32_PART + "{16}";
    public static final String VLID_V3 = "[0-7]" + BASE_32_PART + "{12}3" + BASE_32_PART + "{8}";
    public static final String VLID_V4 = "[0-7]" + BASE_32_PART + "{12}4" + BASE_32_PART + "{4}";

    public static final String ALPHA = "[a-zA-Z]+";
    public static final String ALPHA_LOWERCASE = "[a-z]+";
    public static final String ALPHA_UPPERCASE = "[A-Z]+";
    public static final String ALPHA_NUM = "[a-zA-Z0-9]+";
    public static final String ALPHA_NUM_UNDERSCORE = "\\w+";

    public static final String START = "^";
    public static final String END = "$";

    public static final String START_CAPTURE_GROUP = "(";
    public static final String START_NON_CAPTURE_GROUP = "(?:";
    public static final String END_CAPTURE_GROUP = ")";
    public static final String END_OPTIONAL_CAPTURE_GROUP = ")?";
    public static final String START_OPTIONAL_CAPTURE_GROUP =
            START_NON_CAPTURE_GROUP + PATH + END_OPTIONAL_CAPTURE_GROUP;

    public static final String START_CAPTURE_GROUP_NAME = "?<";
    public static final String END_CAPTURE_GROUP_NAME = ">";
}
