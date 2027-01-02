/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.response;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Location;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.RedirectResponseContract;
import io.valkyrja.http.message.response.throwable.exception.HttpRequestInvalidRedirectStatusCodeException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.http.message.uri.throwable.exception.abstract_.HttpUriInvalidArgumentException;
import org.jspecify.annotations.Nullable;

public class RedirectResponse extends Response implements RedirectResponseContract {

    protected UriContract uri;

    public RedirectResponse() {
        this(new Uri("/"), StatusCode.FOUND, new HeaderCollection());
    }

    public RedirectResponse(
            UriContract uri, StatusCode statusCode, HeaderCollectionContract headers) {
        super(
                new Stream(),
                validateRedirectStatus(statusCode),
                headers.withHeader(buildLocationHeader(uri)));
        this.uri = uri;
    }

    /** Copy a response with the body and the headers that it has. */
    protected RedirectResponse(RedirectResponse response) {
        super(response.stream, response.statusCode, response.headers);
        this.uri = response.uri;
        this.statusPhrase = response.statusPhrase;
        this.protocolVersion = response.protocolVersion;
    }

    public static RedirectResponse createFromUri(
            @Nullable UriContract uri,
            @Nullable StatusCode statusCode,
            @Nullable HeaderCollectionContract headers) {
        UriContract resolvedUri = uri != null ? uri : new Uri("/");
        return new RedirectResponse(
                resolvedUri,
                statusCode != null ? statusCode : StatusCode.FOUND,
                headers != null ? headers : new HeaderCollection());
    }

    @Override
    public UriContract getUri() {
        return uri;
    }

    @Override
    public RedirectResponseContract withUri(UriContract uri) {
        RedirectResponse copy = (RedirectResponse) copy();
        copy.uri = uri;
        copy.headers = headers.withHeader(buildLocationHeader(uri));
        return copy;
    }

    @Override
    public RedirectResponseContract secure(String path, ServerRequestContract request) {
        UriContract requestUri = request.getUri();
        UriContract secureUri =
                new Uri(
                        Scheme.HTTPS,
                        "",
                        "",
                        requestUri.getHost(),
                        requestUri.getPort(),
                        path,
                        "",
                        "");
        return withUri(secureUri);
    }

    @Override
    public RedirectResponseContract back(ServerRequestContract request) {
        String refererLine = request.getHeaders().getHeaderLine("Referer");
        if (refererLine == null || refererLine.isEmpty()) {
            refererLine = "/";
        }

        UriContract refererUri;

        try {
            refererUri = UriFactory.fromString(refererLine);
        } catch (HttpUriInvalidArgumentException e) {
            // A client writes the header, so an invalid one is no error of the application
            return withUri(new Uri("/"));
        }

        UriContract finalUri = isInternalUri(request, refererUri) ? refererUri : new Uri("/");
        return withUri(finalUri);
    }

    @Override
    protected Response copy() {
        return new RedirectResponse(this);
    }

    private boolean isInternalUri(ServerRequestContract request, UriContract uri) {
        String host = uri.getHost();
        // getHost() never returns null, so an empty/equal host check suffices.
        return host.isEmpty() || host.equals(request.getUri().getHost());
    }

    private static HeaderContract buildLocationHeader(UriContract uri) {
        String uriString = uri.toString();
        if (uriString.isEmpty()) {
            uriString = "/";
        }
        return new Location(uriString);
    }

    private static StatusCode validateRedirectStatus(StatusCode statusCode) {
        if (!statusCode.isRedirect()) {
            throw new HttpRequestInvalidRedirectStatusCodeException(
                    "Invalid redirect status code " + statusCode.getValue() + " used.");
        }
        return statusCode;
    }
}
