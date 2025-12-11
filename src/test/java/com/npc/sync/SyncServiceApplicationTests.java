package com.npc.sync;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.npc.sync.util.RecordServiceUtil;
import com.npc.sync.util.FileUtil;
import com.npc.sync.util.PathUtil;

@SpringBootTest
@EnableScheduling
class SyncServiceApplicationTests {

	@Test
	void test() {
		System.out.println("Hello World");
	}

	@Test
	void test2() {
		String filePath = URLDecoder.decode("android\\Test2%2520-%2520%25E5%2589%25AF%25E6%259C%25AC.txt",
				StandardCharsets.UTF_8);
		System.out.println(filePath);
	}

	@Test
	void test3() throws IOException {
		// 1. 读取index文件
		Path indexPath = Paths.get("D:\\Code\\Java\\sync_server\\index\\7bf03fbee6aafd2ffc688f883071824c.json");
		String fileContent = new String(Files.readAllBytes(indexPath),
				StandardCharsets.UTF_8);
		// // 解析原始JSON为Map，使用泛型指定类型
		// Map<String, Long> fileTimestamps = JSON.parseObject(fileContent, new TypeReference<Map<String, Long>>() {
		// });
		JSONObject jsonContent = JSON.parseObject(fileContent);

		// 2. 读取record文件
		String recordFileName = "7bf03fbee6aafd2ffc688f883071824c.record";
		List<JSONObject> records = RecordServiceUtil.readAllRecords(recordFileName);

		for (JSONObject record : records) {
			String operationType = record.getString("operationType");
			String filePath = record.getString("filePath");
			if ("add".equals(operationType)) {
				if (!jsonContent.containsKey(filePath)) {
					jsonContent.put(filePath, 0);
				}
			} else if ("delete".equals(operationType)) {
				jsonContent.remove(filePath);
			}
		}

		// 3. 将修改后的Map转为JSON并写入文件
		Path newIndexPath = Paths.get("D:\\Code\\Java\\sync_server\\index\\7bf03fbee6aafd2ffc688f883071824c_new.json");
		FileUtil.writeFile(newIndexPath, JSON.toJSONString(jsonContent).getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void test4() {
		String serverPath = PathUtil.getServerPath("exam", "1", "1", "mall\\browser\\frontend\\package.json");
		System.out.println(serverPath);
	}
}
