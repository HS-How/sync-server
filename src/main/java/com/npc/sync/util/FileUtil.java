package com.npc.sync.util;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.npc.sync.exception.InsufficientDiskSpaceException;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.http.FullHttpRequest;

@Component
public class FileUtil {

    @SuppressWarnings("unused")
    private static final Logger log = LoggerFactory.getLogger(FileUtil.class);

    public static byte[] getFileContent(FullHttpRequest fullHttpRequest) {
        ByteBuf content = fullHttpRequest.content();
        if (content.hasArray()) {
            return content.array();
        } else {
            byte[] bytes = new byte[content.readableBytes()];
            content.getBytes(content.readerIndex(), bytes);
            return bytes;
        }
    }

    public static void deleteDirectory(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walkFileTree(path, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }

    public static void deleteFile(Path path) throws IOException {
        Files.deleteIfExists(path);
    }
    
    public static void writeFile(Path path, byte[] bytes, StandardOpenOption... options) throws InsufficientDiskSpaceException, IOException {
        try {
            Files.write(path, bytes, options);
        } catch (IOException e) {
            String errorMessage = e.getMessage().toLowerCase();
            if (errorMessage.contains("no space left on device") || 
                errorMessage.contains("设备上没有空间") || 
                errorMessage.contains("磁盘空间不足")) {
                throw new InsufficientDiskSpaceException("写入文件失败，磁盘空间不足: " + path.toString(), e);
            }
            throw e;
        }
    }
}
