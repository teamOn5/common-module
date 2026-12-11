package com.msa.common.monitoring.alert;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import com.msa.common.core.error.ServerErrorEvent;

class DiscordErrorNotifierTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-11T11:52:00+09:00");

    @Test
    void 페이로드에_템플릿_항목이_들어간다() {
        ServerErrorEvent event = new ServerErrorEvent("ORDER_5001", "POST", "/api/v1/orders",
                "com.example.FeignException$ServiceUnavailable", "shop-service 응답 없음");

        String payload = DiscordErrorNotifier.buildPayload(event, "order-service", "prod", NOW);

        assertThat(payload).contains("\"username\":\"System Alert Bot\"")
                .contains("🚨 [ERROR] order-service 장애 발생")
                .contains("\"color\":15548997")
                .contains("\"timestamp\":\"2026-12-11T11:52:00+09:00\"")
                .contains("`prod`")
                .contains("`ORDER_5001`")
                .contains("`POST /api/v1/orders`")
                .contains("com.example.FeignException$ServiceUnavailable")
                .contains("shop-service 응답 없음")
                .contains("\"text\":\"Service: order-service\"");
    }

    @Test
    void 따옴표와_줄바꿈은_JSON_으로_이스케이프한다() {
        ServerErrorEvent event = new ServerErrorEvent("ORDER_5001", "GET", "/a",
                "java.lang.RuntimeException", "say \"hi\"\nnext\\path");

        String payload = DiscordErrorNotifier.buildPayload(event, "order-service", "prod", NOW);

        assertThat(payload).contains("say \\\"hi\\\"\\nnext\\\\path");
    }

    @Test
    void 긴_상세_메시지는_필드_제한에_맞게_잘라낸다() {
        String longDetail = "a".repeat(3000);
        ServerErrorEvent event = new ServerErrorEvent("ORDER_5001", "GET", "/a",
                "java.lang.RuntimeException", longDetail);

        String payload = DiscordErrorNotifier.buildPayload(event, "order-service", "prod", NOW);

        assertThat(payload).doesNotContain("a".repeat(901)).contains("a".repeat(900) + "...");
    }

    @Test
    void 웹훅으로_POST_요청을_보낸다() throws IOException {
        List<String> bodies = new CopyOnWriteArrayList<>();
        List<String> methods = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hook", exchange -> {
            methods.add(exchange.getRequestMethod());
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/hook";
            DiscordErrorNotifier notifier = new DiscordErrorNotifier(url, "order-service", "prod",
                    HttpClient.newHttpClient(), Runnable::run, Clock.systemDefaultZone());

            notifier.onServerError(new ServerErrorEvent("ORDER_5001", "POST", "/api/v1/orders",
                    "java.lang.IllegalStateException", "boom"));

            assertThat(methods).containsExactly("POST");
            assertThat(bodies).hasSize(1);
            assertThat(bodies.get(0)).contains("`ORDER_5001`");
        } finally {
            server.stop(0);
        }
    }
}
