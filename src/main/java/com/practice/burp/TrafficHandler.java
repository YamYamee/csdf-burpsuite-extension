package com.practice.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.handler.*;
import burp.api.montoya.http.message.requests.HttpRequest;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

class TrafficHandler implements HttpHandler {
    private final PrintWriter writer;
    private final String DELIM = " | "; // 파싱하기 편한 구분자

    public TrafficHandler(MontoyaApi api, PrintWriter writer) {
        this.writer = writer;
    }

    private String flat(String data) {
        if (data == null) return "";
        // 줄바꿈만 공백으로 치환 (한 줄에 한 레코드가 핵심)
        return data.replace("\r", " ").replace("\n", " ").trim();
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived responseReceived) {
        HttpRequest req = responseReceived.initiatingRequest();
        String url = req.url().toLowerCase();

        // [필터] Azure 리소스 관리 및 Graph API 관련 도메인만 수집
        if (!url.contains("management.azure.com") && !url.contains("graph.microsoft.com")) {
            return ResponseReceivedAction.continueWith(responseReceived);
        }

        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String method = req.method();
        String status = String.valueOf(responseReceived.statusCode());

        // 응답 바디 UTF-8로 추출
        String body = new String(responseReceived.body().getBytes(), StandardCharsets.UTF_8);
        if (body.length() > 1000) body = body.substring(0, 1000) + "...";

        // 구분자로 연결하여 한 줄로 기록
        synchronized (writer) {
            writer.println(time + DELIM + method + DELIM + flat(req.url()) + DELIM + status + DELIM + flat(body));
            writer.flush();
        }

        return ResponseReceivedAction.continueWith(responseReceived);
    }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent requestToBeSent) {
        return RequestToBeSentAction.continueWith(requestToBeSent);
    }
}