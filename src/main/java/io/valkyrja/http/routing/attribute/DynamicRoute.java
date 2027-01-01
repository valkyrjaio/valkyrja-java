/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.routing.attribute;

import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.routing.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.http.routing.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.http.struct.response.contract.ResponseStructContract;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Repeatable(DynamicRoutes.class)
@Retention(RetentionPolicy.RUNTIME)
public @interface DynamicRoute {

    String path();

    String name();

    Parameter[] parameters() default {};

    RequestMethod[] requestMethods() default {RequestMethod.HEAD, RequestMethod.GET};

    Class<? extends RouteMatchedMiddlewareContract>[] routeMatchedMiddleware() default {};

    Class<? extends RouteDispatchedMiddlewareContract>[] routeDispatchedMiddleware() default {};

    Class<? extends ThrowableCaughtMiddlewareContract>[] throwableCaughtMiddleware() default {};

    Class<? extends SendingResponseMiddlewareContract>[] sendingResponseMiddleware() default {};

    Class<? extends ResponseSentMiddlewareContract>[] responseSentMiddleware() default {};

    Class<? extends RequestStructContract> requestStruct() default RequestStructContract.class;

    Class<? extends ResponseStructContract> responseStruct() default ResponseStructContract.class;
}
