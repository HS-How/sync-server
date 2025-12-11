package com.npc.sync.server;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import com.npc.sync.controller.Endpoint;
import com.npc.sync.controller.EndpointFactory;
import com.npc.sync.exception.GlobalExceptionHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.*;
import io.netty.util.AsciiString;

@Component
@ChannelHandler.Sharable
public class ServerChannelHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

    private static final Logger log = LoggerFactory.getLogger(ServerChannelHandler.class);

    private static final AsciiString CONNECTION = AsciiString.cached("Connection");
    private static final AsciiString KEEP_ALIVE = AsciiString.cached("keep-alive");
    private static final AsciiString CONTENT_TYPE = AsciiString.cached("Content-Type");
    private static final AsciiString CONTENT_LENGTH = AsciiString.cached("Content-Length");

    @Value("${sync.config.prefix-uri}")
    private String prefixUri;

    @Autowired
    private GlobalExceptionHandler globalExceptionHandler;

    @Autowired
    private EndpointFactory requestStrategyFactory;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest fullHttpRequest) {
        log.info("--------------开始处理 HTTP 请求------------------");

        FullHttpResponse response;
        try {
            String requestUri = fullHttpRequest.uri();
            HttpMethod method = fullHttpRequest.method();
            log.info("收到{}请求: {}", method, requestUri);
            if (!requestUri.startsWith(prefixUri)) {
                throw new IllegalArgumentException("无效的uri请求:" + requestUri);
            }

            String endpointString = requestUri.substring(prefixUri.length());
            Endpoint endpoint = requestStrategyFactory.getEndpoint(method, endpointString);
            Object result = endpoint.handle(fullHttpRequest);
            
            byte[] responseBytes = result.toString().getBytes(StandardCharsets.UTF_8);
            response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK,
                    Unpooled.wrappedBuffer(responseBytes));
            response.headers().set(CONTENT_TYPE, "application/json; charset=utf-8");
            response.headers().setInt(CONTENT_LENGTH, response.content().readableBytes());
        } catch (Exception e) {
            response = globalExceptionHandler.handleException(e);
        }

        boolean keepAlive = HttpUtil.isKeepAlive(fullHttpRequest);
        if (!keepAlive) {
            ctx.write(response).addListener(ChannelFutureListener.CLOSE);
        } else {
            response.headers().set(CONNECTION, KEEP_ALIVE);
            ctx.write(response);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("通道处理异常", cause);
        FullHttpResponse response = globalExceptionHandler.handleException((Exception) cause);
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) {
        ctx.flush();
    }

}
