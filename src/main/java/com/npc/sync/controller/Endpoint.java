package com.npc.sync.controller;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;

public interface Endpoint {
    Object handle(FullHttpRequest fullHttpRequest) throws Exception;
    String getEndpoint();
    HttpMethod getSupportedMethod();
}
