package com.npc.sync.controller.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.controller.Endpoint;
import com.npc.sync.util.PathUtil;
import com.npc.sync.util.RedisUtil;

import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.util.CharsetUtil;

@Component
public class RecordOpenFile implements Endpoint {

    @SuppressWarnings("unused")
    private static final Logger log = LoggerFactory.getLogger(RecordOpenFile.class);

    @Value("${sync.config.redis-open-file-expire-time}")
    private long redisOpenFileExpireTime;

    @Autowired
    private RedisUtil redisUtil;

    @Override
    public Object handle(FullHttpRequest fullHttpRequest) throws Exception {
        JSONObject jsonObject = JSON.parseObject(fullHttpRequest.content().toString(CharsetUtil.UTF_8));
        String userId = jsonObject.getString("userId");
        String projectName = jsonObject.getString("projectName");
        String projectId = jsonObject.getString("projectId");
        String filePath = jsonObject.getString("filePath");

        String redisKey = String.format("openfile:%s:%s", userId, projectId);

        //将用户路径的filePath转换为服务器路径
        String serverFilePath = PathUtil.getServerPath(projectName, userId, projectId, filePath);

        boolean result = redisUtil.lSet(redisKey, serverFilePath, redisOpenFileExpireTime);

        JSONObject response = new JSONObject();
        if (result) {
            response.put("result", true);
            response.put("message", "文件打开记录已成功保存");
        } else {
            response.put("result", false);
            response.put("message", "文件打开记录保存失败");
        }

        return response.toString();
    }

    @Override
    public String getEndpoint() {
        return "recordOpenFile";
    }

    @Override
    public HttpMethod getSupportedMethod() {
        return HttpMethod.POST;
    }

}
