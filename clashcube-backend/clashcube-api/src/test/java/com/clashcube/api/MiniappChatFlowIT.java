package com.clashcube.api;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 与联调面板一致：能力 → mock 开通 → chat/session → chat/send + chat/stream（SSE 文本）。
 * <p>依赖 Docker（Testcontainers）。本机未启动 Docker 时整类会被跳过（{@code disabledWithoutDocker}），Maven 仍为成功。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.profiles.active=mysql",
        "app.ship.token=test-ship-token",
        "app.jwt.secret=test-jwt-secret-test-jwt-secret-test-jwt-secret-test-jwt-secret"
    }
)
public class MiniappChatFlowIT {
  @Container
  static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
      .withDatabaseName("clashcube")
      .withUsername("clashcube")
      .withPassword("clashcube");

  @DynamicPropertySource
  static void props(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", mysql::getJdbcUrl);
    r.add("spring.datasource.username", mysql::getUsername);
    r.add("spring.datasource.password", mysql::getPassword);
    r.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    r.add("spring.flyway.enabled", () -> "true");
    r.add("spring.flyway.locations", () -> "classpath:db/migration");
  }

  @LocalServerPort
  int port;

  @Autowired
  TestRestTemplate rest;

  @Test
  void chatFlow_openId_bind_capability_mock_send_stream() {
    String base = "http://127.0.0.1:" + port;

    var loginHeaders = new HttpHeaders();
    loginHeaders.setContentType(MediaType.APPLICATION_JSON);
    ResponseEntity<Map> login = rest.exchange(
        base + "/api/auth/login",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("openId", "it-chat-openid", "nickname", "IT"), loginHeaders),
        Map.class
    );
    assertThat(login.getStatusCode().value()).isEqualTo(200);
    String token = String.valueOf(login.getBody().get("token"));
    assertThat(token).isNotBlank();

    var auth = new HttpHeaders();
    auth.setBearerAuth(token);
    auth.setContentType(MediaType.APPLICATION_JSON);

    ResponseEntity<Map> bind = rest.exchange(
        base + "/api/device/bind",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("deviceUuid", "00:11:22:33:44:55", "deviceName", "it-device"), auth),
        Map.class
    );
    assertThat(bind.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(bind.getBody().get("code"))).isEqualTo("200");

    ResponseEntity<Map> cap0 = rest.exchange(
        base + "/api/account/capability",
        HttpMethod.GET,
        new HttpEntity<>(auth),
        Map.class
    );
    assertThat(cap0.getStatusCode().value()).isEqualTo(200);
    @SuppressWarnings("unchecked")
    Map<String, Object> cap0Data = (Map<String, Object>) cap0.getBody().get("data");
    assertThat(cap0Data.get("chatEnabled")).isEqualTo(false);

    ResponseEntity<Map> act = rest.exchange(
        base + "/api/account/mock/activate-key",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("apiKey", "sk-test-1234567890abcd", "llmModel", "moonshot/kimi-k2.5"), auth),
        Map.class
    );
    assertThat(act.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(act.getBody().get("code"))).isEqualTo("200");

    ResponseEntity<Map> chatSess = rest.exchange(
        base + "/api/chat/session/00%3A11%3A22%3A33%3A44%3A55",
        HttpMethod.GET,
        new HttpEntity<>(auth),
        Map.class
    );
    assertThat(chatSess.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(chatSess.getBody().get("code"))).isEqualTo("200");
    @SuppressWarnings("unchecked")
    Map<String, Object> sessData = (Map<String, Object>) chatSess.getBody().get("data");
    String sessionId = String.valueOf(sessData.get("sessionId"));
    assertThat(sessionId).isNotBlank();

    ResponseEntity<Map> send = rest.exchange(
        base + "/api/chat/send",
        HttpMethod.POST,
        new HttpEntity<>(Map.of(
            "deviceUuid", "00:11:22:33:44:55",
            "text", "你好",
            "sessionId", sessionId,
            "stream", true
        ), auth),
        Map.class
    );
    assertThat(send.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(send.getBody().get("code"))).isEqualTo("200");

    HttpHeaders streamHeaders = new HttpHeaders();
    streamHeaders.setBearerAuth(token);
    streamHeaders.setAccept(java.util.List.of(MediaType.TEXT_EVENT_STREAM));

    ResponseEntity<String> sse = rest.exchange(
        base + "/api/chat/stream/00%3A11%3A22%3A33%3A44%3A55?sessionId=" + sessionId,
        HttpMethod.GET,
        new HttpEntity<>(streamHeaders),
        String.class
    );
    assertThat(sse.getStatusCode().value()).isEqualTo(200);
    assertThat(sse.getBody()).contains("event:connected");
    assertThat(sse.getBody()).contains("chat_reply");
    assertThat(sse.getBody()).contains("event:done");
  }

  @Test
  void chatSend_douyinScheduledPublish_requiresRealExecutor() {
    String base = "http://127.0.0.1:" + port;

    var loginHeaders = new HttpHeaders();
    loginHeaders.setContentType(MediaType.APPLICATION_JSON);
    ResponseEntity<Map> login = rest.exchange(
        base + "/api/auth/login",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("openId", "it-douyin-openid", "nickname", "IT"), loginHeaders),
        Map.class
    );
    assertThat(login.getStatusCode().value()).isEqualTo(200);
    String token = String.valueOf(login.getBody().get("token"));
    assertThat(token).isNotBlank();

    var auth = new HttpHeaders();
    auth.setBearerAuth(token);
    auth.setContentType(MediaType.APPLICATION_JSON);

    ResponseEntity<Map> bind = rest.exchange(
        base + "/api/device/bind",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("deviceUuid", "00:11:22:33:44:66", "deviceName", "it-device-2"), auth),
        Map.class
    );
    assertThat(bind.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(bind.getBody().get("code"))).isEqualTo("200");

    ResponseEntity<Map> act = rest.exchange(
        base + "/api/account/mock/activate-key",
        HttpMethod.POST,
        new HttpEntity<>(Map.of("apiKey", "sk-test-1234567890abcd", "llmModel", "moonshot/kimi-k2.5"), auth),
        Map.class
    );
    assertThat(act.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(act.getBody().get("code"))).isEqualTo("200");

    ResponseEntity<Map> chatSess = rest.exchange(
        base + "/api/chat/session/00%3A11%3A22%3A33%3A44%3A66",
        HttpMethod.GET,
        new HttpEntity<>(auth),
        Map.class
    );
    assertThat(chatSess.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(chatSess.getBody().get("code"))).isEqualTo("200");
    @SuppressWarnings("unchecked")
    Map<String, Object> sessData = (Map<String, Object>) chatSess.getBody().get("data");
    String sessionId = String.valueOf(sessData.get("sessionId"));
    assertThat(sessionId).isNotBlank();

    ResponseEntity<Map> send = rest.exchange(
        base + "/api/chat/send",
        HttpMethod.POST,
        new HttpEntity<>(Map.of(
            "deviceUuid", "00:11:22:33:44:66",
            "text", "请把这个视频上传到抖音并设置定时发布到今晚 8 点",
            "sessionId", sessionId,
            "stream", true
        ), auth),
        Map.class
    );
    assertThat(send.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(send.getBody().get("code"))).isEqualTo("409");
    assertThat(String.valueOf(send.getBody().get("errorCode"))).isEqualTo("CHAT_ACTION_NOT_SUPPORTED");
  }
}
