/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.support;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public final class UrlEncoding {

    /** A percent sign that starts no escape; the decoder throws for one. */
    private static final Pattern MALFORMED_ESCAPE_PATTERN = Pattern.compile("%(?![0-9A-Fa-f]{2})");

    private UrlEncoding() {}

    /**
     * Decode a url encoded value. A percent sign that starts no escape stays as it is.
     *
     * @param value the encoded value
     * @return the decoded value
     */
    public static String decode(String value) {
        return URLDecoder.decode(
                MALFORMED_ESCAPE_PATTERN.matcher(value).replaceAll("%25"), StandardCharsets.UTF_8);
    }
}
