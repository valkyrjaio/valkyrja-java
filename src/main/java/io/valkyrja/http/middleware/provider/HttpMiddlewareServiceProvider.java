/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.middleware.provider;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import java.util.Map;
import java.util.function.Consumer;

@SuppressWarnings({"unchecked", "rawtypes"})
public class HttpMiddlewareServiceProvider implements ServiceProviderContract {

    @Override
    public Map<Class<?>, Consumer<ContainerContract>> publishers() {
        return Map.of(
                RequestReceivedHandlerContract.class,
                        HttpMiddlewareServiceProvider::publishRequestReceivedHandler,
                ThrowableCaughtHandlerContract.class,
                        HttpMiddlewareServiceProvider::publishThrowableCaughtHandler,
                SendingResponseHandlerContract.class,
                        HttpMiddlewareServiceProvider::publishSendingResponseHandler,
                ResponseSentHandlerContract.class,
                        HttpMiddlewareServiceProvider::publishResponseSentHandler);
    }

    public static void publishRequestReceivedHandler(ContainerContract container) {
        HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
        container.setSingleton(
                RequestReceivedHandlerContract.class,
                new RequestReceivedHandler(
                        container, config.requestReceivedMiddleware().toArray(new Class[0])));
    }

    public static void publishThrowableCaughtHandler(ContainerContract container) {
        HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
        container.setSingleton(
                ThrowableCaughtHandlerContract.class,
                new ThrowableCaughtHandler(
                        container, config.throwableCaughtMiddleware().toArray(new Class[0])));
    }

    public static void publishSendingResponseHandler(ContainerContract container) {
        HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
        container.setSingleton(
                SendingResponseHandlerContract.class,
                new SendingResponseHandler(
                        container, config.sendingResponseMiddleware().toArray(new Class[0])));
    }

    public static void publishResponseSentHandler(ContainerContract container) {
        HttpConfigContract config = container.getSingleton(HttpConfigContract.class);
        container.setSingleton(
                ResponseSentHandlerContract.class,
                new ResponseSentHandler(
                        container, config.responseSentMiddleware().toArray(new Class[0])));
    }
}
