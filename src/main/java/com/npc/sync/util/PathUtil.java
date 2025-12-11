package com.npc.sync.util;

import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PathUtil {

    private static final Logger log = LoggerFactory.getLogger(PathUtil.class);

    private static String baseProjectDir;
    private static String indexFileDir;

    @Value("${sync.config.base-project-dir}")
    public void setBaseProjectDir(String dir) {
        PathUtil.baseProjectDir = dir;
    }

    @Value("${sync.config.index-file-dir}")
    public void setIndexFileDir(String dir) {
        PathUtil.indexFileDir = dir;
    }

    public static String getBaseProjectDir() {
        return baseProjectDir;
    }

    public static String getIndexFileDir() {
        return indexFileDir;
    }

    public static String getServerPath(String projectName, String userId, String projectId, String clientPath) {
        // 统一路径分隔符
        String normalizedPath = clientPath.replace('\\', '/');
        
        // 获取相对路径
        String relativePath;
        int projectNameIndex = normalizedPath.lastIndexOf("/" + projectName + "/");
        if (projectNameIndex != -1) {
            relativePath = normalizedPath.substring(projectNameIndex + projectName.length() + 1);
        } else {
            // 如果找不到项目名，则使用整个路径
            relativePath = normalizedPath;
        }
        
        log.info("relativePath: {}", relativePath);
        log.info("baseProjectDir: {}", baseProjectDir);
        
        // 构建服务器路径
        String serverPath = Paths.get(baseProjectDir, userId, projectId, relativePath).toString();
        log.info("serverPath: {}", serverPath);
        return serverPath;
    }

}
