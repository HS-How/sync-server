package com.npc.sync.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import io.netty.handler.codec.http.HttpMethod;

@Component
public class EndpointFactory {

    // private static ApplicationContext applicationContext;

    private final Map<HttpMethod, Map<String, Endpoint>> strategies;

    public EndpointFactory(List<Endpoint> endpointStrategies) {
        this.strategies = endpointStrategies.stream()
            .collect(Collectors.groupingBy(Endpoint::getSupportedMethod,
                Collectors.toMap(Endpoint::getEndpoint, strategy -> strategy)));
    }

    // public static RequestStrategy getStrategy(String endpoint) {
    //     return switch (endpoint) {
    //         case "mkdir" -> applicationContext.getBean(MkdirStrategy.class);
    //         case "getfileconfig" -> applicationContext.getBean(GetFileConfigStrategy.class);
    //         case "deletefile" -> applicationContext.getBean(DeleteFileStrategy.class);
    //         case "deletedir" -> applicationContext.getBean(DeleteDirStrategy.class);
    //         case "uploadfile", "updatefile", "savefileconfig" -> applicationContext.getBean(UploadFileStrategy.class);
    //         default -> throw new IllegalArgumentException("Unsupported endpoint: " + endpoint);
    //     };
    // }

    public Endpoint getEndpoint(HttpMethod method, String endpoint) {
        Map<String, Endpoint> endpointStrategies = strategies.get(method);
        if (endpointStrategies == null) {
            throw new IllegalArgumentException("不支持的 HTTP 方法: " + method);
        }
        Endpoint strategy = endpointStrategies.get(endpoint);
        if (strategy == null) {
            throw new IllegalArgumentException("不支持的 endpoint: " + endpoint);
        }
        return strategy;
    }
}
