/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request.factory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.file.contract.UploadedFileContract;
import io.valkyrja.http.message.request.data.ParsedRequestBody;
import io.valkyrja.http.message.request.factory.RequestBodyFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidFormBodyException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link RequestBodyFactory}. */
final class RequestBodyFactoryTest {

    @Test
    void parseUrlEncodedReturnsEmptyForNull() {
        assertTrue(RequestBodyFactory.parseUrlEncoded(null).isEmpty());
    }

    @Test
    void parseUrlEncodedReturnsEmptyForBlank() {
        assertTrue(RequestBodyFactory.parseUrlEncoded("").isEmpty());
    }

    @Test
    void parseUrlEncodedDecodesPairsAndToleratesGaps() {
        // Leading '?', a valued pair, a valueless pair, an empty pair, and a percent-encoded value.
        var params = RequestBodyFactory.parseUrlEncoded("?a=1&flag&&b=two%20words");

        assertEquals(3, params.size());
        assertEquals(List.of("1"), params.get("a"));
        assertEquals(List.of(""), params.get("flag"));
        assertEquals(List.of("two words"), params.get("b"));
    }

    @Test
    void parseUrlEncodedKeepsEveryValueOfARepeatedName() {
        var params = RequestBodyFactory.parseUrlEncoded("b=2&a=1&b=&b=2");

        assertEquals(List.of("b", "a"), List.copyOf(params.keySet()));
        assertEquals(List.of("2", "", "2"), params.get("b"));
    }

    @Test
    void parseMultipartKeepsEveryValueOfARepeatedName() {
        String part = "--B\r\nContent-Disposition: form-data; name=\"tag\"\r\n\r\n";
        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=B",
                        (part + "b\r\n" + part + "a\r\n--B--\r\n")
                                .getBytes(StandardCharsets.UTF_8));

        assertEquals(Map.of("tag", List.of("b", "a")), parsed.parsedBody());
    }

    @Test
    void parseMultipartKeepsEveryFileOfARepeatedName() {
        String part =
                "--B\r\nContent-Disposition: form-data; name=\"docs[]\"; filename=\"#\"\r\n\r\n\r\n";
        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=B",
                        (part.replace("#", "b.txt") + part.replace("#", "a.txt") + "--B--\r\n")
                                .getBytes(StandardCharsets.UTF_8));

        assertEquals(
                List.of("b.txt", "a.txt"),
                parsed.files().get("docs[]").stream()
                        .map(UploadedFileContract::getClientFilename)
                        .toList());
    }

    @Test
    void parseUrlEncodedKeepsAMalformedEscape() {
        assertEquals(
                Map.of("q", List.of("100%"), "%zz", List.of("%2"), "a b", List.of("/")),
                RequestBodyFactory.parseUrlEncoded("q=100%&%zz=%2&a+b=%2F"));
    }

    @Test
    void parseUrlEncodedBodyPopulatesParsedBody() {
        var parsed =
                RequestBodyFactory.parse(
                        "application/x-www-form-urlencoded",
                        "a=1&b=2".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("1"), parsed.parsedBody().get("a"));
        assertEquals(List.of("2"), parsed.parsedBody().get("b"));
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseIgnoresUnhandledContentType() {
        var parsed =
                RequestBodyFactory.parse(
                        "application/json", "{\"a\":1}".getBytes(StandardCharsets.UTF_8));

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseHandlesNullContentTypeAndBody() {
        var parsed = RequestBodyFactory.parse(null, null);

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseMultipartWithoutBoundaryThrows() {
        byte[] body = "--B\r\n".getBytes(StandardCharsets.UTF_8);

        assertThrows(
                HttpRequestInvalidFormBodyException.class,
                () -> RequestBodyFactory.parse("multipart/form-data", body));
    }

    @Test
    void parseMultipartWithAnotherBoundaryThrows() {
        byte[] body = "--B\r\n".getBytes(StandardCharsets.UTF_8);

        assertThrows(
                HttpRequestInvalidFormBodyException.class,
                () -> RequestBodyFactory.parse("multipart/form-data; boundary=C", body));
    }

    @Test
    void parseMultipartReadsTheBoundaryInAnyCase() {
        String body = "--B\r\nContent-Disposition: form-data; name=\"a\"\r\n\r\nb\r\n--B--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; Boundary=B", body.getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("b"), parsed.parsedBody().get("a"));
    }

    @Test
    void parseMultipartWithoutBoundaryAndBodyIsEmpty() {
        var parsed = RequestBodyFactory.parse("multipart/form-data", new byte[0]);

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseMultipartWithEmptyBodyIsEmpty() {
        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=B", "".getBytes(StandardCharsets.UTF_8));

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseMultipartExtractsFieldsAndFiles() {
        String body =
                "--B\r\n"
                        + "Content-Disposition: form-data; name=\"field\"\r\n"
                        + "X-Extra: ignored\r\n"
                        + "\r\n"
                        + "value1\r\n"
                        + "--B\r\n"
                        + "Content-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n"
                        + "Content-Type: text/plain\r\n"
                        + "\r\n"
                        + "file contents\r\n"
                        + "--B--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=B", body.getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("value1"), parsed.parsedBody().get("field"));

        UploadedFileContract file = parsed.files().get("file").get(0);
        assertNotNull(file);
        assertEquals("a.txt", file.getClientFilename());
        assertEquals("text/plain", file.getClientMediaType());
        assertEquals("file contents", file.getStream().getContents());
    }

    @Test
    void parseMultipartKeepsEveryByteOfAFile() {
        var content = new byte[] {(byte) 0x89, (byte) 0xff, 0x0d, 0x0a, 0x0d, 0x0a, 0x00, 0x0a};
        var body = new ByteArrayOutputStream();
        body.writeBytes(
                ("--B\r\n"
                                + "Content-Disposition: form-data; name=\"title\"\r\n\r\n"
                                + "café\r\n"
                                + "--B\r\n"
                                + "Content-Disposition: form-data; name=\"file\";"
                                + " filename=\"é.png\"\r\n\r\n")
                        .getBytes(StandardCharsets.UTF_8));
        body.writeBytes(content);
        body.writeBytes("\r\n--B--\r\n".getBytes(StandardCharsets.UTF_8));

        var parsed =
                RequestBodyFactory.parse("multipart/form-data; boundary=B", body.toByteArray());
        UploadedFileContract file = parsed.files().get("file").get(0);

        assertEquals(List.of("café"), parsed.parsedBody().get("title"));
        assertNotNull(file);
        assertEquals("é.png", file.getClientFilename());
        assertEquals(content.length, file.getSize());
        assertArrayEquals(content, file.getStream().getBytes());
    }

    @Test
    void parseMultipartHandlesLineFeedOnlyNewlines() {
        // LF-only separators exercise the \n leading strip, the \n\n header separator, and the \n
        // trailing strip.
        String body =
                "--C\n" + "Content-Disposition: form-data; name=\"f\"\n" + "\n" + "v\n" + "--C--\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=C", body.getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("v"), parsed.parsedBody().get("f"));
    }

    @Test
    void parseMultipartSkipsPartWithoutHeaderSeparator() {
        String body = "--D\r\n" + "garbage-no-separator\r\n" + "--D--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=D", body.getBytes(StandardCharsets.UTF_8));

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseMultipartSkipsPartWithoutName() {
        String body =
                "--E\r\n" + "Content-Disposition: form-data\r\n" + "\r\n" + "val\r\n" + "--E--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=E", body.getBytes(StandardCharsets.UTF_8));

        assertTrue(parsed.parsedBody().isEmpty());
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void parseMultipartFileWithoutContentTypeHasBlankMediaType() {
        String body =
                "--F\r\n"
                        + "Content-Disposition: form-data; name=\"file\"; filename=\"b.bin\"\r\n"
                        + "\r\n"
                        + "data\r\n"
                        + "--F--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=F", body.getBytes(StandardCharsets.UTF_8));

        UploadedFileContract file = parsed.files().get("file").get(0);
        assertNotNull(file);
        assertEquals("b.bin", file.getClientFilename());
        assertEquals("", file.getClientMediaType());
    }

    @Test
    void parseMultipartToleratesSegmentWithoutLeadingNewline() {
        // Malformed: no CRLF between the boundary and the part headers.
        String body =
                "--G"
                        + "Content-Disposition: form-data; name=\"x\"\r\n"
                        + "\r\n"
                        + "xv\r\n"
                        + "--G--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=G", body.getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("xv"), parsed.parsedBody().get("x"));
    }

    @Test
    void parseMultipartToleratesSegmentWithoutTrailingNewline() {
        // Malformed: no CRLF between the part content and the closing boundary.
        String body =
                "--H\r\n"
                        + "Content-Disposition: form-data; name=\"y\"\r\n"
                        + "\r\n"
                        + "yv"
                        + "--H--\r\n";

        var parsed =
                RequestBodyFactory.parse(
                        "multipart/form-data; boundary=H", body.getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("yv"), parsed.parsedBody().get("y"));
    }

    @Test
    void parsedRequestBodyDefensivelyCopies() {
        var parsed = new ParsedRequestBody(Map.of("a", List.of("1")), java.util.Map.of());

        assertEquals(List.of("1"), parsed.parsedBody().get("a"));
        assertTrue(parsed.files().isEmpty());
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new RequestBodyFactory() {});
    }
}
