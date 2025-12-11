package com.npc.sync.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.ReadLock;
import java.util.concurrent.locks.ReentrantReadWriteLock.WriteLock;
import java.util.List;
import java.util.ArrayList;
import com.alibaba.fastjson2.JSONObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.alibaba.fastjson2.JSON;

public class RecordServiceUtil {

    private static final Logger log = LoggerFactory.getLogger(RecordServiceUtil.class);

    private static final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
    private static final WriteLock writeLock = rwLock.writeLock();
    private static final ReadLock readLock = rwLock.readLock();

    public static boolean recordModified(String recordFilePath, String operationType, String filePath) {
        writeLock.lock();
        try {
            Path path = Paths.get(PathUtil.getIndexFileDir(), recordFilePath);
            Files.createDirectories(path.getParent());

            // 创建JSON对象
            Map<String, String> record = new HashMap<>();
            record.put("operationType", operationType);
            record.put("filePath", filePath);
            String jsonRecord = JSON.toJSONString(record) + System.lineSeparator();

            // 使用UTF-8编码写入文件
            FileUtil.writeFile(path, jsonRecord.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (IOException e) {
            log.error("记录修改操作失败", e);
            return false;
        } finally {
            writeLock.unlock();
        }
    }

    public static List<JSONObject> readAllRecords(String recordFilePath) {
        readLock.lock();
        try {
            List<JSONObject> records = new ArrayList<>();
            Path filePath = Paths.get(PathUtil.getIndexFileDir(), recordFilePath);
            
            if (!Files.exists(filePath)) {
                log.info("记录文件不存在: {}", filePath);
                return records;
            }
            
            try {
                // 使用UTF-8编码读取文件
                List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
                for (String line : lines) {
                    if (!line.trim().isEmpty()) {
                        JSONObject record = JSON.parseObject(line);
                        records.add(record);
                    }
                }
            } catch (IOException e) {
                log.error("读取记录文件失败", e);
            }
            return records;
        } finally {
            readLock.unlock();
        }
    }

    public static void clearAllRecords(String recordFilePath) {
        writeLock.lock();
        try {
            Files.deleteIfExists(Paths.get(PathUtil.getIndexFileDir(), recordFilePath));
        } catch (IOException e) {
            log.error("清除记录文件失败", e);
        } finally {
            writeLock.unlock();
        }
    }
}
