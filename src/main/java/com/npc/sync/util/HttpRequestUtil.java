package com.npc.sync.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URL;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class HttpRequestUtil {
    @SuppressWarnings("unused")
    private static final Logger log = LoggerFactory.getLogger(HttpRequestUtil.class);

    private static final int CONNECT_TIMEOUT = 5000;
    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT))
            .build();

    public static CompletableFuture<String> sendPostRequestAsync(String urlString, String jsonBody) {
        try {
            URL url = new URL(urlString);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(url.toURI())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> {
                        if (response.statusCode() >= 200 && response.statusCode() < 300) {
                            return response.body();
                        } else {
                            throw new RuntimeException("向" + urlString + "发送通知失败: " + response.statusCode());
                        }
                    });
        } catch (Exception e) {
            log.error("创建请求时发生错误: {}", urlString, e);
            return CompletableFuture.failedFuture(e);
        }
    }
}
