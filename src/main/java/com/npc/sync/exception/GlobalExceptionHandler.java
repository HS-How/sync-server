package com.npc.sync.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import io.netty.handler.codec.http.*;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelException;
import io.netty.util.AsciiString;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

@Component
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final AsciiString CONTENT_TYPE = AsciiString.cached("Content-Type");
    private static final AsciiString CONTENT_LENGTH = AsciiString.cached("Content-Length");

    private static final Map<Class<? extends Exception>, ExceptionInfo> EXCEPTION_MAP = Map.of(
        IllegalArgumentException.class, new ExceptionInfo(HttpResponseStatus.BAD_REQUEST, "请求参数错误"),
        FileNotFoundException.class, new ExceptionInfo(HttpResponseStatus.NOT_FOUND, "文件未找到"),
        IOException.class, new ExceptionInfo(HttpResponseStatus.INTERNAL_SERVER_ERROR, "读取文件失败"),
        IllegalStateException.class, new ExceptionInfo(HttpResponseStatus.FORBIDDEN, "权限不足"),
        DecoderException.class, new ExceptionInfo(HttpResponseStatus.BAD_REQUEST, "解码错误"),
        EncoderException.class, new ExceptionInfo(HttpResponseStatus.INTERNAL_SERVER_ERROR, "编码错误"),
        ChannelException.class, new ExceptionInfo(HttpResponseStatus.INTERNAL_SERVER_ERROR, "通道错误"),
        InsufficientDiskSpaceException.class, new ExceptionInfo(HttpResponseStatus.INSUFFICIENT_STORAGE, "磁盘空间不足")
    );

    public FullHttpResponse handleException(Exception e) {
        ExceptionInfo info = EXCEPTION_MAP.getOrDefault(e.getClass(), 
            new ExceptionInfo(HttpResponseStatus.INTERNAL_SERVER_ERROR, "服务器内部错误"));
        
        log.error(info.message, e);
        return createErrorResponse(info.status, info.message + ": " + e.getMessage());
    }

    private FullHttpResponse createErrorResponse(HttpResponseStatus status, String message) {
        JSONObject jsonResponse = new JSONObject();
        jsonResponse.put("result", false);
        jsonResponse.put("message", message);
        
        byte[] responseBytes = JSON.toJSONString(jsonResponse).getBytes(StandardCharsets.UTF_8);
        FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status,
                Unpooled.wrappedBuffer(responseBytes));
        response.headers().set(CONTENT_TYPE, "application/json; charset=utf-8");
        response.headers().setInt(CONTENT_LENGTH, response.content().readableBytes());
        return response;
    }

    private static class ExceptionInfo {
        HttpResponseStatus status;
        String message;

        ExceptionInfo(HttpResponseStatus status, String message) {
            this.status = status;
            this.message = message;
        }
    }
}
