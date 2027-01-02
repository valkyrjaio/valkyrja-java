/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.entry.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpContent;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.HttpUtil;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.codec.http.LastHttpContent;
import io.netty.util.ReferenceCountUtil;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.entry.abstract_.WorkerApp;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HTTP entry point for the Netty worker runtime.
 *
 * <p>Bootstraps the application once, then registers a Netty pipeline that dispatches every
 * incoming request to an isolated {@link io.valkyrja.container.manager.ChildContainer} for the
 * lifetime of that request and writes the framework response back through the channel.
 */
public class NettyApp extends WorkerApp {

    /**
     * Start the Netty server worker loop.
     *
     * @param config the HTTP configuration
     * @throws InterruptedException if the server thread is interrupted
     */
    public void run(HttpConfigContract config) throws InterruptedException {
        server(config).closeFuture().sync();
    }

    /**
     * Bind and start the Netty server, returning the bound channel without blocking.
     *
     * <p>{@link #run} calls this and then blocks on the channel's close future. Exposed separately
     * so the server can be started, exercised, and stopped (e.g. from a test) by closing the
     * returned channel. The boss/worker event-loop groups are shut down when the channel closes —
     * whether that is a worker shutdown or a test closing the channel — mirroring the {@code
     * finally} in the blocking loop; if start-up fails before the channel is returned, they are
     * shut down too.
     *
     * @param config the HTTP configuration
     * @return the bound server channel
     * @throws InterruptedException if the bind is interrupted
     */
    public Channel server(HttpConfigContract config) throws InterruptedException {
        ApplicationContract app = bootstrap(config);
        ContainerData data = (ContainerData) app.getContainer().getData();

        EventLoopGroup bossGroup = new NioEventLoopGroup(1);
        EventLoopGroup workerGroup = new NioEventLoopGroup();

        boolean started = false;
        try {
            Channel channel =
                    new ServerBootstrap()
                            .group(bossGroup, workerGroup)
                            .channel(NioServerSocketChannel.class)
                            .childHandler(
                                    new ChannelInitializer<SocketChannel>() {
                                        @Override
                                        protected void initChannel(SocketChannel ch) {
                                            ch.pipeline().addLast(new HttpServerCodec());
                                            ch.pipeline()
                                                    .addLast(
                                                            getBodyLimitHandler(
                                                                    config.requestBodyLimit()));
                                            ch.pipeline()
                                                    .addLast(
                                                            new HttpObjectAggregator(
                                                                    config.requestBodyLimit()));
                                            ch.pipeline()
                                                    .addLast(
                                                            new SimpleChannelInboundHandler<
                                                                    FullHttpRequest>() {
                                                                @Override
                                                                protected void channelRead0(
                                                                        ChannelHandlerContext ctx,
                                                                        FullHttpRequest req) {
                                                                    if (req.decoderResult()
                                                                            .isFailure()) {
                                                                        emit(
                                                                                getInvalidRequestResponse(),
                                                                                ctx);

                                                                        return;
                                                                    }

                                                                    handle(
                                                                            app,
                                                                            data,
                                                                            () ->
                                                                                    getRequest(
                                                                                            ctx,
                                                                                            req),
                                                                            response ->
                                                                                    emit(
                                                                                            response,
                                                                                            ctx));
                                                                }
                                                            });
                                        }
                                    })
                            .bind(config.port())
                            .sync()
                            .channel();
            channel.closeFuture()
                    .addListener(
                            future -> {
                                bossGroup.shutdownGracefully();
                                workerGroup.shutdownGracefully();
                            });
            started = true;
            return channel;
        } finally {
            if (!started) {
                bossGroup.shutdownGracefully();
                workerGroup.shutdownGracefully();
            }
        }
    }

    /**
     * Get the framework request from a Netty channel context and request.
     *
     * @param ctx the Netty channel handler context
     * @param nettyRequest the incoming Netty HTTP request
     * @return the current server request
     */
    public ServerRequestContract getRequest(
            ChannelHandlerContext ctx, FullHttpRequest nettyRequest) {
        String uri = nettyRequest.uri();
        int queryStart = uri.indexOf('?');
        String query = queryStart >= 0 ? uri.substring(queryStart + 1) : null;

        Map<String, String> headers = new LinkedHashMap<>();
        for (Map.Entry<String, String> header : nettyRequest.headers()) {
            headers.merge(
                    header.getKey(), header.getValue(), (existing, next) -> existing + ", " + next);
        }

        SocketAddress remote = ctx.channel().remoteAddress();
        String remoteAddr =
                remote instanceof InetSocketAddress inet
                        ? inet.getAddress().getHostAddress()
                        : null;

        return request(
                nettyRequest.method().name(),
                uri,
                query,
                nettyRequest.protocolVersion().text(),
                remoteAddr,
                headers,
                ByteBufUtil.getBytes(nettyRequest.content()));
    }

    /**
     * Write a framework response back out through the Netty channel, then close the connection.
     *
     * @param response the framework response
     * @param ctx the Netty channel handler context to write through
     */
    public void emit(ResponseContract response, ChannelHandlerContext ctx) {
        write(response, ctx).addListener(ChannelFutureListener.CLOSE);
    }

    /**
     * Write a framework response back out through the Netty channel.
     *
     * @param response the framework response
     * @param ctx the Netty channel handler context to write through
     * @return the result of the write
     */
    public ChannelFuture write(ResponseContract response, ChannelHandlerContext ctx) {
        byte[] body = getBodyBytes(response);

        FullHttpResponse nettyResponse =
                new DefaultFullHttpResponse(
                        HttpVersion.HTTP_1_1,
                        HttpResponseStatus.valueOf(
                                response.getStatusCode().getValue(), response.getReasonPhrase()),
                        Unpooled.wrappedBuffer(body));

        sendHeaders(response, nettyResponse.headers()::add);
        nettyResponse.headers().set(HttpHeaderNames.CONTENT_LENGTH, body.length);

        return ctx.writeAndFlush(nettyResponse);
    }

    /**
     * Get the channel handler that answers 413 to a request body larger than the limit.
     *
     * @param requestBodyLimit the largest request body, in bytes
     * @return the channel handler
     */
    public ChannelHandler getBodyLimitHandler(int requestBodyLimit) {
        return new ChannelInboundHandlerAdapter() {
            private long size;
            private boolean tooLarge;

            @Override
            public void channelRead(ChannelHandlerContext ctx, Object message) {
                if (!tooLarge && isTooLarge(message)) {
                    tooLarge = true;
                    write(getTooLargeRequestResponse(), ctx);
                }

                if (!tooLarge) {
                    ctx.fireChannelRead(message);

                    return;
                }

                // A client that is still sending can miss the answer on a closed connection, so the
                // rest of the body is discarded first.
                ReferenceCountUtil.release(message);

                if (message instanceof LastHttpContent) {
                    ctx.close();
                }
            }

            private boolean isTooLarge(Object message) {
                if (message instanceof HttpRequest request) {
                    size = 0;

                    // The content length of a request that is not valid can be no number.
                    if (request.decoderResult().isFailure()) {
                        return false;
                    }

                    return HttpUtil.getContentLength(request, 0L) > requestBodyLimit;
                }

                if (message instanceof HttpContent content) {
                    size += content.content().readableBytes();
                }

                return size > requestBodyLimit;
            }
        };
    }
}
