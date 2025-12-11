package com.npc.sync;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;

@SpringBootTest
public class DiskTest {
    @Value("${sync.config.space-threshold-percent}")
    private int spaceThresholdPercent;

    @Value("${sync.config.file-root-dir}")
    private String fileRootDir;

    @Test
    public void testDiskSpaceThreshold() {
        File rootDir = new File(fileRootDir);
        long totalSpace = rootDir.getTotalSpace();
        long usableSpace = rootDir.getUsableSpace();
        
        // 使用可用空间来近似计算使用率
        double usedPercentage = (double) (totalSpace - usableSpace) / totalSpace * 100;
        
        System.out.println("估计的磁盘使用率: " + String.format("%.2f", usedPercentage) + "%");
    }
}
