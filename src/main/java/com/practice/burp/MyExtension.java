package com.practice.burp;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class MyExtension implements BurpExtension {
    private PrintWriter writer;
    private final String FILE_PATH = "azure_raw_logs.txt"; // 확장자를 txt로 변경

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("Azure Raw Log Collector");

        try {
            File file = new File(FILE_PATH);
            FileOutputStream fos = new FileOutputStream(file, true);

            // 한글 깨짐 방지용 BOM 삽입
            if (file.length() == 0) {
                fos.write(0xEF); fos.write(0xBB); fos.write(0xBF);
            }

            writer = new PrintWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8));
            api.http().registerHttpHandler(new TrafficHandler(api, writer));

            api.logging().logToOutput("📝 로그 수집 중: " + file.getAbsolutePath());
        } catch (IOException e) {
            api.logging().logToError("파일 에러: " + e.getMessage());
        }
    }
}