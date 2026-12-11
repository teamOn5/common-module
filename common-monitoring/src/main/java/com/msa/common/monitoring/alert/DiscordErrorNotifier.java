package com.msa.common.monitoring.alert;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.msa.common.core.error.ServerErrorEvent;
import com.msa.common.core.error.ServerErrorNotifier;

public class DiscordErrorNotifier implements ServerErrorNotifier {

    private static final Logger log = LoggerFactory.getLogger(DiscordErrorNotifier.class);

    private static final String USERNAME = "System Alert Bot";
    private static final int COLOR_RED = 15548997;
    private static final int FIELD_LIMIT = 900;
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final URI webhookUri;
    private final String serviceName;
    private final String environment;
    private final HttpClient httpClient;
    private final Executor executor;
    private final Clock clock;

    public DiscordErrorNotifier(String webhookUrl, String serviceName, String environment) {
        this(webhookUrl, serviceName, environment, HttpClient.newHttpClient(), ForkJoinPool.commonPool(),
                Clock.systemDefaultZone());
    }

    DiscordErrorNotifier(String webhookUrl, String serviceName, String environment, HttpClient httpClient,
                         Executor executor, Clock clock) {
        this.webhookUri = URI.create(Objects.requireNonNull(webhookUrl, "webhookUrl 은 null 일 수 없습니다."));
        this.serviceName = serviceName;
        this.environment = environment;
        this.httpClient = httpClient;
        this.executor = executor;
        this.clock = clock;
    }

    @Override
    public void onServerError(ServerErrorEvent event) {
        String payload = buildPayload(event, serviceName, environment, OffsetDateTime.now(clock));
        executor.execute(() -> send(payload));
    }

    private void send(String payload) {
        HttpRequest request = HttpRequest.newBuilder(webhookUri)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 300) {
                log.warn("Discord 웹훅 응답이 실패입니다. status={}", response.statusCode());
            }
        } catch (IOException e) {
            log.warn("Discord 웹훅 전송에 실패했습니다: {}", e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static String buildPayload(ServerErrorEvent event, String serviceName, String environment,
                               OffsetDateTime timestamp) {
        String timestampText = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(timestamp.truncatedTo(ChronoUnit.SECONDS));
        String fields = String.join(",",
                field("🌐 환경 (Env)", "`" + clip(environment) + "`", true),
                field("🏷️ 에러 코드", "`" + clip(event.code()) + "`", true),
                field("🔗 API 경로", "`" + clip(event.method()) + " " + clip(event.path()) + "`", false),
                field("💥 예외 클래스 (Exception)", codeBlock(event.exceptionName()), false),
                field("📋 상세 정보 (Details)", codeBlock(event.detail()), false));
        String embed = "{"
                + "\"title\":" + quote("🚨 [ERROR] " + serviceName + " 장애 발생") + ","
                + "\"description\":" + quote("**서버 내부 오류가 발생했습니다**") + ","
                + "\"color\":" + COLOR_RED + ","
                + "\"timestamp\":" + quote(timestampText) + ","
                + "\"fields\":[" + fields + "],"
                + "\"footer\":{\"text\":" + quote("Service: " + serviceName) + "}"
                + "}";
        return "{\"username\":" + quote(USERNAME) + ",\"embeds\":[" + embed + "]}";
    }

    private static String field(String name, String value, boolean inline) {
        return "{\"name\":" + quote(name) + ",\"value\":" + quote(value) + ",\"inline\":" + inline + "}";
    }

    private static String codeBlock(String text) {
        return "```text\n" + clip(text) + "\n```";
    }

    private static String clip(String text) {
        if (text == null || text.isEmpty()) {
            return "-";
        }
        return text.length() <= FIELD_LIMIT ? text : text.substring(0, FIELD_LIMIT) + "...";
    }

    private static String quote(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 2).append('"');
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
