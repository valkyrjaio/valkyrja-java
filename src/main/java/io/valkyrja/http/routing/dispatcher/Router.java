/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.routing.dispatcher;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.factory.ResponseFactory;
import io.valkyrja.http.message.response.factory.contract.ResponseFactoryContract;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.routing.matcher.Matcher;
import io.valkyrja.http.routing.matcher.contract.MatcherContract;
import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.http.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.http.routing.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.routing.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.http.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.routing.middleware.handler.contract.RouteNotMatchedHandlerContract;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Router implements RouterContract {

    protected ContainerContract container;
    protected MatcherContract matcher;
    protected ResponseFactoryContract responseFactory;
    protected ThrowableCaughtHandlerContract throwableCaughtHandler;
    protected RouteMatchedHandlerContract routeMatchedHandler;
    protected RouteNotMatchedHandlerContract routeNotMatchedHandler;
    protected RouteDispatchedHandlerContract routeDispatchedHandler;
    protected SendingResponseHandlerContract sendingResponseHandler;
    protected ResponseSentHandlerContract responseSentHandler;

    public Router() {
        this(new Container());
    }

    public Router(ContainerContract container) {
        this(
                container,
                new Matcher(new RouteCollection(), container),
                new ResponseFactory(),
                new ThrowableCaughtHandler(container),
                new RouteMatchedHandler(container),
                new RouteNotMatchedHandler(container),
                new RouteDispatchedHandler(container),
                new SendingResponseHandler(container),
                new ResponseSentHandler(container));
    }

    public Router(
            ContainerContract container,
            MatcherContract matcher,
            ResponseFactoryContract responseFactory,
            ThrowableCaughtHandlerContract throwableCaughtHandler,
            RouteMatchedHandlerContract routeMatchedHandler,
            RouteNotMatchedHandlerContract routeNotMatchedHandler,
            RouteDispatchedHandlerContract routeDispatchedHandler,
            SendingResponseHandlerContract sendingResponseHandler,
            ResponseSentHandlerContract responseSentHandler) {
        this.container = container;
        this.matcher = matcher;
        this.responseFactory = responseFactory;
        this.throwableCaughtHandler = throwableCaughtHandler;
        this.routeMatchedHandler = routeMatchedHandler;
        this.routeNotMatchedHandler = routeNotMatchedHandler;
        this.routeDispatchedHandler = routeDispatchedHandler;
        this.sendingResponseHandler = sendingResponseHandler;
        this.responseSentHandler = responseSentHandler;
    }

    @Override
    public ResponseContract dispatch(ServerRequestContract request) {
        Object matchedRoute = attemptToMatchRoute(request);

        if (matchedRoute instanceof ResponseContract response) {
            return routeNotMatchedHandler.routeNotMatched(request, response);
        }

        return dispatchRoute(request, (RouteContract) matchedRoute);
    }

    @Override
    public ResponseContract dispatchRoute(ServerRequestContract request, RouteContract route) {
        routeMatched(route);

        RouteMatchedResult routeAfterMiddlewareResult =
                routeMatchedHandler.routeMatched(request, route);

        if (routeAfterMiddlewareResult.response() != null) {
            return routeAfterMiddlewareResult.response();
        }

        RouteContract routeAfterMiddleware = routeAfterMiddlewareResult.route();

        container.setSingleton(RouteContract.class, routeAfterMiddleware);

        ResponseContract response =
                routeAfterMiddleware.getHandler().apply(container, routeAfterMiddleware);

        return routeDispatchedHandler.routeDispatched(request, response, routeAfterMiddleware);
    }

    protected Object attemptToMatchRoute(ServerRequestContract request) {
        // A plus sign in a path is a plus sign, but the decoder reads one as a space
        String requestPath =
                URLDecoder.decode(
                        request.getUri().getPath().replace("+", "%2B"), StandardCharsets.UTF_8);

        RouteContract route = matcher.match(requestPath, request.getMethod());

        if (route != null) {
            return route;
        }

        if (matcher.match(requestPath, RequestMethod.ANY) != null) {
            return responseFactory.createResponse(
                    null,
                    StatusCode.METHOD_NOT_ALLOWED,
                    new HeaderCollection(
                            new Header(
                                    HeaderName.ALLOW,
                                    getAllowedRequestMethods(requestPath).toArray())));
        }

        return responseFactory.createResponse(null, StatusCode.NOT_FOUND, null);
    }

    /**
     * Get the request methods that a path matches a route under.
     *
     * @param path the path
     * @return the value of each request method
     */
    protected List<String> getAllowedRequestMethods(String path) {
        List<String> allowedMethods = new ArrayList<>();

        for (RequestMethod requestMethod : RequestMethod.all()) {
            if (matcher.match(path, requestMethod) != null) {
                allowedMethods.add(requestMethod.getValue());
            }
        }

        return allowedMethods;
    }

    @SuppressWarnings("unchecked")
    protected void routeMatched(RouteContract route) {
        routeMatchedHandler.add(route.getRouteMatchedMiddleware().toArray(new Class[0]));
        routeDispatchedHandler.add(route.getRouteDispatchedMiddleware().toArray(new Class[0]));
        throwableCaughtHandler.add(route.getThrowableCaughtMiddleware().toArray(new Class[0]));
        sendingResponseHandler.add(route.getSendingResponseMiddleware().toArray(new Class[0]));
        responseSentHandler.add(route.getResponseSentMiddleware().toArray(new Class[0]));

        container.setSingleton(RouteContract.class, route);
    }
}
