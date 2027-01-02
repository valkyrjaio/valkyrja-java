/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.uri.factory;

import io.valkyrja.http.message.constant.Port;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.constant.Char;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidFromStringException;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidPathException;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidPortException;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidQueryException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public abstract class UriFactory {

    /**
     * The user info, the host and the port of an authority. {@link URI} gives none of them for a
     * host with an underscore or a non-ASCII character.
     */
    private static final Pattern AUTHORITY_PATTERN =
            Pattern.compile(
                    "(?:(?:([^:@]*)(?::([^@]*))?@)?(\\[[^\\[\\]]+\\]|[^:@\\[\\]]+)(?::([0-9]{0,5}))?)?");

    /** A path or a scheme. A host can start with {@code http} too, as {@code httpd:8080} does. */
    private static final Pattern SCHEME_OR_PATH_PATTERN =
            Pattern.compile("^(?:/|https?:|http[^/.:?#]*://)", Pattern.CASE_INSENSITIVE);

    public static UriContract fromString(String uri) {
        if (!uri.isEmpty() && !SCHEME_OR_PATH_PATTERN.matcher(uri).find()) {
            uri = "//" + uri;
        }

        URI parsed;

        try {
            parsed = new URI(uri);
        } catch (URISyntaxException e) {
            throw new HttpUriInvalidFromStringException("Invalid uri `" + uri + "` provided", e);
        }

        String scheme = emptyIfNull(parsed.getScheme());
        String authority = emptyIfNull(parsed.getRawAuthority());
        Scheme filteredScheme = filterScheme(scheme);
        Matcher matcher = AUTHORITY_PATTERN.matcher(authority);

        // A browser reads `https:/host` as a uri with a host, so a scheme needs a host here
        if (!matcher.matches()
                || (!scheme.isEmpty() && (filteredScheme == Scheme.EMPTY || authority.isEmpty()))) {
            throw new HttpUriInvalidFromStringException("Invalid uri `" + uri + "` provided");
        }

        String port = emptyIfNull(matcher.group(4));

        return new Uri(
                filteredScheme,
                emptyIfNull(matcher.group(1)),
                emptyIfNull(matcher.group(2)),
                emptyIfNull(matcher.group(3)),
                port.isEmpty() ? 0 : Integer.parseInt(port),
                parsed.getRawPath(),
                emptyIfNull(parsed.getRawQuery()),
                emptyIfNull(parsed.getRawFragment()));
    }

    public static String toString(UriContract uri) {
        return getSchemeStringPart(uri)
                + getAuthorityStringPart(uri)
                + getPathStringPart(uri)
                + getQueryStringPart(uri)
                + getFragmentStringPart(uri);
    }

    public static Scheme filterScheme(String scheme) {
        scheme = scheme.toLowerCase(Locale.ROOT);
        scheme = scheme.replaceAll(":(//)?$", "");

        for (Scheme s : Scheme.values()) {
            if (s.getValue().equals(scheme)) {
                return s;
            }
        }

        return Scheme.EMPTY;
    }

    public static void validatePort(int port) {
        if (!Port.isValid(port)) {
            throw new HttpUriInvalidPortException(
                    "Invalid port `%" + port + "` specified; must be a valid TCP/UDP port");
        }
    }

    /**
     * The user info allows the unreserved characters, the sub-delimiters, and a colon. The colon
     * separates the username from the password, and a password can contain one.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-3.2.1">RFC 3986 section 3.2.1</a>
     */
    public static String filterUserInfo(String userInfo) {
        return encode(userInfo, Char.USER_INFO);
    }

    /**
     * A host is either an IP literal or a reg-name. An IP literal is in brackets and holds
     * characters that a reg-name does not allow, so this method does not encode one.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-3.2.2">RFC 3986 section 3.2.2</a>
     */
    public static String filterHost(String host) {
        host = host.toLowerCase(Locale.ROOT);

        if (host.startsWith("[") && host.endsWith("]")) {
            return host;
        }

        return encode(host, Char.HOST);
    }

    /**
     * The path allows the unreserved characters, the sub-delimiters, a colon, an at sign, and a
     * forward slash.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-3.3">RFC 3986 section 3.3</a>
     */
    public static String filterPath(String path) {
        validatePath(path);

        path = encode(path, Char.PATH);

        if (path.startsWith("/")) {
            return "/" + path.replaceAll("^/+", "");
        }

        return path;
    }

    public static void validatePath(String path) {
        if (path.contains("?")) {
            throw new HttpUriInvalidPathException(
                    "Invalid path of `" + path + "` provided; must not contain a query string");
        }

        if (path.contains("#")) {
            throw new HttpUriInvalidPathException(
                    "Invalid path of `" + path + "` provided; must not contain a URI fragment");
        }
    }

    /**
     * The query allows the unreserved characters, the sub-delimiters, a colon, an at sign, a
     * forward slash, and a question mark.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-3.4">RFC 3986 section 3.4</a>
     */
    public static String filterQuery(String query) {
        validateQuery(query);

        return encode(query.replaceAll("^\\?+", ""), Char.QUERY);
    }

    public static void validateQuery(String query) {
        if (query.contains("#")) {
            throw new HttpUriInvalidQueryException(
                    "Invalid query string of `"
                            + query
                            + "` provided; must not contain a URI fragment");
        }
    }

    /**
     * The fragment allows the same characters as the query.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-3.5">RFC 3986 section 3.5</a>
     */
    public static String filterFragment(String fragment) {
        validateFragment(fragment);

        return encode(fragment.replaceAll("^#+", ""), Char.QUERY);
    }

    public static void validateFragment(String fragment) {}

    public static boolean isStandardPort(Scheme scheme, String host, int port) {
        if (scheme == Scheme.EMPTY) {
            return !host.isEmpty() && port <= 0;
        }

        if (host.isEmpty() || port <= 0) {
            return true;
        }

        return isStandardUnsecurePort(scheme, port) || isStandardSecurePort(scheme, port);
    }

    public static boolean isStandardUnsecurePort(Scheme scheme, int port) {
        return scheme == Scheme.HTTP && port == Port.HTTP;
    }

    public static boolean isStandardSecurePort(Scheme scheme, int port) {
        return scheme == Scheme.HTTPS && port == Port.HTTPS;
    }

    public static String getSchemeStringPart(UriContract uri) {
        Scheme scheme = uri.getScheme();

        if (scheme != Scheme.EMPTY) {
            return scheme.getValue() + ":";
        }

        return "";
    }

    public static String getAuthorityStringPart(UriContract uri) {
        String authority = uri.getAuthority();

        if (!authority.isEmpty()) {
            return "//" + authority;
        }

        return "";
    }

    public static String getPathStringPart(UriContract uri) {
        String path = uri.getPath();

        if (!path.isEmpty()) {
            if (path.charAt(0) != '/') {
                path = "/" + path;
            }

            return path;
        }

        return "";
    }

    public static String getQueryStringPart(UriContract uri) {
        String query = uri.getQuery();

        if (!query.isEmpty()) {
            return "?" + query;
        }

        return "";
    }

    public static String getFragmentStringPart(UriContract uri) {
        String fragment = uri.getFragment();

        if (!fragment.isEmpty()) {
            return "#" + fragment;
        }

        return "";
    }

    /**
     * Percent-encode the characters that a uri component does not allow unencoded.
     *
     * <p>A character that is already part of a valid percent-encoded triplet is not encoded a
     * second time; the triplet keeps its meaning and its hexadecimal digits become uppercase. A
     * percent sign that does not begin a valid triplet is a literal percent sign, so this method
     * encodes it.
     *
     * <p>The first group matches a valid percent-encoded triplet, so the pattern claims one before
     * it reads the percent sign as a character to encode.
     *
     * @see <a href="https://tools.ietf.org/html/rfc3986#section-2.1">RFC 3986 section 2.1</a>
     * @param value the component value
     * @param allowed the character class atoms the component allows, from {@link Char}
     */
    private static String encode(String value, String allowed) {
        Pattern pattern = Pattern.compile("(%[A-Fa-f0-9]{2})|[^" + allowed + "]+");
        Matcher matcher = pattern.matcher(value);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String triplet = matcher.group(1);
            String replacement =
                    triplet != null
                            ? triplet.toUpperCase(Locale.ROOT)
                            : percentEncode(matcher.group());

            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }

        matcher.appendTail(result);

        return result.toString();
    }

    private static String emptyIfNull(@Nullable String value) {
        return value != null ? value : "";
    }

    /** Percent-encode every UTF-8 byte of a value that a uri component does not allow. */
    private static String percentEncode(String value) {
        StringBuilder encoded = new StringBuilder();

        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            encoded.append('%').append(String.format("%02X", b));
        }

        return encoded.toString();
    }
}
