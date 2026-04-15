package com.clashcube.api;

import java.util.List;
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

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.profiles.active=mysql",
        "app.ship.token=test-ship-token",
        "app.jwt.secret=test-jwt-secret-test-jwt-secret-test-jwt-secret-test-jwt-secret"
    }
)
public class OrderFlowIT {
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
  TestRestTemplate http;

  private String url(String path) {
    return "http://localhost:" + port + path;
  }

  private static HttpHeaders jsonHeaders() {
    HttpHeaders h = new HttpHeaders();
    h.setContentType(MediaType.APPLICATION_JSON);
    return h;
  }

  private static HttpHeaders jsonAuth(String token) {
    HttpHeaders h = jsonHeaders();
    h.setBearerAuth(token);
    return h;
  }

  @Test
  void endToEnd_order_pay_ship_confirmDelivery() {
    // Register
    ResponseEntity<Map> reg = http.exchange(
        url("/api/auth/register"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("email", "u1@example.com", "password", "Passw0rd!"), jsonHeaders()),
        Map.class
    );
    assertThat(reg.getStatusCode().value()).isEqualTo(200);
    String token = String.valueOf(reg.getBody().get("token"));
    assertThat(token).isNotBlank();

    // Get a SKU
    ResponseEntity<List> skus = http.getForEntity(url("/api/skus"), List.class);
    assertThat(skus.getStatusCode().value()).isEqualTo(200);
    assertThat(skus.getBody()).isNotEmpty();
    Map firstSku = (Map) skus.getBody().getFirst();
    long skuId = ((Number) firstSku.get("id")).longValue();

    // Create order (multi-line, same sku twice -> merged)
    Map<String, Object> orderReq = Map.of(
        "receiverName", "Alice",
        "receiverPhone", "13800000000",
        "receiverAddress", "Shanghai",
        "lines", List.of(
            Map.of("skuId", skuId, "quantity", 1),
            Map.of("skuId", skuId, "quantity", 2)
        )
    );
    ResponseEntity<Map> created = http.exchange(
        url("/api/orders"),
        HttpMethod.POST,
        new HttpEntity<>(orderReq, jsonAuth(token)),
        Map.class
    );
    assertThat(created.getStatusCode().value()).isEqualTo(200);
    long orderId = ((Number) created.getBody().get("orderId")).longValue();

    // Create payment
    ResponseEntity<Map> payment = http.exchange(
        url("/api/payments"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("orderId", orderId, "channel", "alipay"), jsonAuth(token)),
        Map.class
    );
    assertThat(payment.getStatusCode().value()).isEqualTo(200);
    long paymentId = ((Number) payment.getBody().get("paymentId")).longValue();

    // Mock webhook paid (idempotent)
    Map<String, Object> webhookReq = Map.of(
        "paymentId", paymentId,
        "eventId", "evt_test_1",
        "providerTradeNo", "trade_test_1"
    );
    ResponseEntity<Map> webhook1 = http.exchange(
        url("/api/payments/webhook/mock"),
        HttpMethod.POST,
        new HttpEntity<>(webhookReq, jsonAuth(token)),
        Map.class
    );
    assertThat(webhook1.getStatusCode().value()).isEqualTo(200);
    ResponseEntity<Map> webhook2 = http.exchange(
        url("/api/payments/webhook/mock"),
        HttpMethod.POST,
        new HttpEntity<>(webhookReq, jsonAuth(token)),
        Map.class
    );
    assertThat(webhook2.getStatusCode().value()).isEqualTo(200);

    // Ship (admin token)
    HttpHeaders shipHeaders = jsonHeaders();
    shipHeaders.add("X-Ship-Token", "test-ship-token");
    ResponseEntity<Map> shipped = http.exchange(
        url("/api/fulfillment/ship"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("orderId", orderId, "carrier", "SF", "trackingNo", "SF123"), shipHeaders),
        Map.class
    );
    assertThat(shipped.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(shipped.getBody().get("shippingStatus"))).isEqualTo("SHIPPED");

    // Confirm delivery (user)
    ResponseEntity<Map> delivered = http.exchange(
        url("/api/orders/" + orderId + "/confirm-delivery"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of(), jsonAuth(token)),
        Map.class
    );
    assertThat(delivered.getStatusCode().value()).isEqualTo(200);
    assertThat(String.valueOf(delivered.getBody().get("shippingStatus"))).isEqualTo("DELIVERED");
  }
}

