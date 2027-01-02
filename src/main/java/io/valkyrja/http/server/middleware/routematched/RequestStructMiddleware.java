/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.server.middleware.routematched;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.http.struct.throwable.exception.HttpStructRepeatedFieldException;
import org.jspecify.annotations.Nullable;

public class RequestStructMiddleware implements RouteMatchedMiddlewareContract {

    @Override
    public RouteMatchedResult routeMatched(
            ServerRequestContract request,
            RouteContract route,
            RouteMatchedHandlerContract handler) {
        if (route.hasRequestStruct()) {
            RequestStructContract struct = route.getRequestStruct();
            ResponseContract response = ensureRequestConformsToMessage(request, route, struct);
            if (response != null) {
                return new RouteMatchedResult(route, response);
            }
        }

        return handler.routeMatched(request, route);
    }

    protected @Nullable ResponseContract ensureRequestConformsToMessage(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        ResponseContract extra = ensureRequestHasNoExtraData(request, route, struct);
        if (extra != null) return extra;
        ResponseContract repeated = ensureRequestRepeatsNoField(request, route, struct);
        if (repeated != null) return repeated;
        return ensureRequestIsValid(request, route, struct);
    }

    protected @Nullable ResponseContract ensureRequestHasNoExtraData(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        if (struct.determineIfRequestContainsExtraData(request)) {
            return getExtraDataErrorResponse(request, route, struct);
        }
        return null;
    }

    protected ResponseContract getExtraDataErrorResponse(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        return new Response(
                new io.valkyrja.http.message.stream.Stream(),
                StatusCode.CONTENT_TOO_LARGE,
                new HeaderCollection());
    }

    protected @Nullable ResponseContract ensureRequestRepeatsNoField(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        try {
            struct.getDataFromRequest(request);
        } catch (HttpStructRepeatedFieldException exception) {
            return getRepeatedFieldErrorResponse(request, route, struct);
        }
        return null;
    }

    protected ResponseContract getRepeatedFieldErrorResponse(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        return new Response(
                new io.valkyrja.http.message.stream.Stream(),
                StatusCode.BAD_REQUEST,
                new HeaderCollection());
    }

    protected @Nullable ResponseContract ensureRequestIsValid(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        if (!struct.validate(request).isValid()) {
            return getValidationErrorsResponse(request, route, struct);
        }
        return null;
    }

    protected ResponseContract getValidationErrorsResponse(
            ServerRequestContract request, RouteContract route, RequestStructContract struct) {
        return new Response(
                new io.valkyrja.http.message.stream.Stream(),
                StatusCode.BAD_REQUEST,
                new HeaderCollection());
    }
}
