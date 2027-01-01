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
            "[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[1-8][0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}";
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

    protected static final String VLID_TIME_PART = "[0-7]" + BASE_32_PART + "{12}";
    protected static final String VLID_V1_PART = "1" + BASE_32_PART + "{12}";
    protected static final String VLID_V2_PART = "2" + BASE_32_PART + "{16}";
    protected static final String VLID_V3_PART = "3" + BASE_32_PART + "{8}";
    protected static final String VLID_V4_PART = "4" + BASE_32_PART + "{4}";

    public static final String VLID =
            VLID_TIME_PART
                    + "(?:"
                    + VLID_V1_PART
                    + "|"
                    + VLID_V2_PART
                    + "|"
                    + VLID_V3_PART
                    + "|"
                    + VLID_V4_PART
                    + ")";
    public static final String VLID_V1 = VLID_TIME_PART + VLID_V1_PART;
    public static final String VLID_V2 = VLID_TIME_PART + VLID_V2_PART;
    public static final String VLID_V3 = VLID_TIME_PART + VLID_V3_PART;
    public static final String VLID_V4 = VLID_TIME_PART + VLID_V4_PART;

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
