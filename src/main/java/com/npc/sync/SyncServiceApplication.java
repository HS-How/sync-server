package com.npc.sync;

import java.io.File;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import jakarta.annotation.PostConstruct;

@SpringBootApplication
@MapperScan("com.npc.sync.mapper")
@EnableScheduling
public class SyncServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(SyncServiceApplication.class, args);
	}

	@PostConstruct
	public void LogFolderInit() {
		File logDir = new File("logs");
		if (!logDir.exists()) {
			logDir.mkdirs();
			System.out.println("Logs directory created: " + logDir.getAbsolutePath());
		} else {
			System.out.println("Logs directory already exists: " + logDir.getAbsolutePath());
		}
	}
}
