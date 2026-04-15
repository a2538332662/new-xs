package com.clashcube.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.profiles.active=mysql",
        "app.ship.token=test-ship-token",
        "app.jwt.secret=test-jwt-secret-test-jwt-secret-test-jwt-secret-test-jwt-secret",
        "app.admin.jwt.secret=test-admin-jwt-secret-test-admin-jwt-secret-test-admin-jwt-secret",
        "app.admin.bootstrap-token=test-admin-bootstrap-token"
    }
)
public class AdminRbacIT {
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

  @Autowired
  JdbcTemplate jdbc;

  @Autowired
  PasswordEncoder passwordEncoder;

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

  private long roleId(String code) {
    return jdbc.queryForObject("SELECT id FROM admin_roles WHERE code = ? LIMIT 1", Long.class, code);
  }

  private long createAdmin(String email, String password, String roleCode) {
    String hash = passwordEncoder.encode(password);
    jdbc.update("INSERT INTO admin_users (email, password_hash, status) VALUES (?, ?, 'ACTIVE')", email, hash);
    Long id = jdbc.queryForObject("SELECT id FROM admin_users WHERE email = ? LIMIT 1", Long.class, email);
    long adminId = id == null ? -1 : id;
    jdbc.update("INSERT INTO admin_user_roles (admin_user_id, role_id) VALUES (?, ?)", adminId, roleId(roleCode));
    return adminId;
  }

  private String loginAdmin(String email, String password) {
    ResponseEntity<Map> resp = http.exchange(
        url("/admin/api/auth/login"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("email", email, "password", password), jsonHeaders()),
        Map.class
    );
    assertThat(resp.getStatusCode().value()).isEqualTo(200);
    return String.valueOf(resp.getBody().get("token"));
  }

  @Test
  void rbac_and_field_redaction_matrix() {
    // Create base user + order + payment via public APIs
    ResponseEntity<Map> reg = http.exchange(
        url("/api/auth/register"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("email", "u2@example.com", "password", "Passw0rd!"), jsonHeaders()),
        Map.class
    );
    assertThat(reg.getStatusCode().value()).isEqualTo(200);
    String userToken = String.valueOf(reg.getBody().get("token"));
    assertThat(userToken).isNotBlank();

    ResponseEntity<List> skus = http.getForEntity(url("/api/skus"), List.class);
    assertThat(skus.getStatusCode().value()).isEqualTo(200);
    Map firstSku = (Map) skus.getBody().getFirst();
    long skuId = ((Number) firstSku.get("id")).longValue();

    Map<String, Object> orderReq = Map.of(
        "receiverName", "Alice Zhang",
        "receiverPhone", "13812341234",
        "receiverAddress", "北京市朝阳区望京街道1号",
        "lines", List.of(Map.of("skuId", skuId, "quantity", 1))
    );
    ResponseEntity<Map> created = http.exchange(
        url("/api/orders"),
        HttpMethod.POST,
        new HttpEntity<>(orderReq, jsonAuth(userToken)),
        Map.class
    );
    assertThat(created.getStatusCode().value()).isEqualTo(200);
    long orderId = ((Number) created.getBody().get("orderId")).longValue();

    ResponseEntity<Map> pay = http.exchange(
        url("/api/payments"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("orderId", orderId, "channel", "alipay"), jsonAuth(userToken)),
        Map.class
    );
    assertThat(pay.getStatusCode().value()).isEqualTo(200);
    long paymentId = ((Number) pay.getBody().get("paymentId")).longValue();

    // mock paid to generate payment event raw_body / providerTradeNo
    ResponseEntity<Map> webhook = http.exchange(
        url("/api/payments/webhook/mock"),
        HttpMethod.POST,
        new HttpEntity<>(Map.of("paymentId", paymentId, "eventId", "evt_rbac_1", "providerTradeNo", "20260101000000000001"), jsonAuth(userToken)),
        Map.class
    );
    assertThat(webhook.getStatusCode().value()).isEqualTo(200);

    Long userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ? LIMIT 1", Long.class, "u2@example.com");
    assertThat(userId).isNotNull();

    // Create audit row with sensitive diff
    jdbc.update(
        "INSERT INTO admin_audit_log (admin_user_id, action, target_type, target_id, request_id, ip, user_agent, diff_json, created_at) "
            + "VALUES (NULL,'TEST_DIFF','order',?,NULL,'127.0.0.1','it',?,?)",
        Long.toString(orderId),
        "{\"email\":\"u2@example.com\",\"receiverPhone\":\"13812341234\",\"receiverAddress\":\"北京市朝阳区望京街道1号\",\"providerTradeNo\":\"20260101000000000001\"}",
        Instant.now()
    );
    // Non-JSON diff to ensure fallback redaction works
    jdbc.update(
        "INSERT INTO admin_audit_log (admin_user_id, action, target_type, target_id, request_id, ip, user_agent, diff_json, created_at) "
            + "VALUES (NULL,'TEST_DIFF_TEXT','order',?,NULL,'127.0.0.1','it',?,?)",
        Long.toString(orderId),
        "changed receiverPhone=13812341234 email=u2@example.com address=北京市朝阳区望京街道1号",
        Instant.now()
    );

    // Create admins
    createAdmin("admin@example.com", "AdminPass1!", "ADMIN");
    createAdmin("ops@example.com", "OpsPass1!", "OPS");
    createAdmin("support@example.com", "SupportPass1!", "SUPPORT");
    createAdmin("finance@example.com", "FinancePass1!", "FINANCE");

    String adminToken = loginAdmin("admin@example.com", "AdminPass1!");
    String opsToken = loginAdmin("ops@example.com", "OpsPass1!");
    String supportToken = loginAdmin("support@example.com", "SupportPass1!");
    String financeToken = loginAdmin("finance@example.com", "FinancePass1!");

    // SUPPORT: can read orders, but no amount/pii
    ResponseEntity<Map> supportOrders = http.exchange(
        url("/admin/api/orders?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportOrders.getStatusCode().value()).isEqualTo(200);
    List items = (List) supportOrders.getBody().get("items");
    assertThat(items).isNotEmpty();
    Map first = (Map) items.getFirst();
    assertThat(((Number) first.get("amountCents")).intValue()).isLessThan(0);
    assertThat(String.valueOf(first.get("receiverPhone"))).contains("****");
    assertThat(String.valueOf(first.get("receiverAddress"))).contains("…");

    // SUPPORT: order detail also masked + amount hidden
    ResponseEntity<Map> supportOrderDetail = http.exchange(
        url("/admin/api/orders/" + orderId),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportOrderDetail.getStatusCode().value()).isEqualTo(200);
    Map supportOrder = (Map) supportOrderDetail.getBody().get("order");
    assertThat(((Number) supportOrder.get("amountCents")).intValue()).isLessThan(0);
    assertThat(String.valueOf(supportOrder.get("receiverPhone"))).contains("****");
    assertThat(String.valueOf(supportOrder.get("receiverAddress"))).contains("…");

    // SUPPORT: payments forbidden
    ResponseEntity<Map> supportPayments = http.exchange(
        url("/admin/api/payments?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportPayments.getStatusCode().value()).isEqualTo(403);

    // SUPPORT: user detail masked + totals null
    ResponseEntity<Map> supportUser = http.exchange(
        url("/admin/api/users/" + userId),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportUser.getStatusCode().value()).isEqualTo(200);
    Map supportUserRow = (Map) supportUser.getBody().get("user");
    assertThat(String.valueOf(supportUserRow.get("email"))).contains("***@");
    assertThat(supportUser.getBody().get("totalPaidCents")).isNull();
    assertThat(supportUser.getBody().get("userPiiVisible")).isEqualTo(false);

    // OPS: users detail not masked + totals visible
    ResponseEntity<Map> opsUser = http.exchange(
        url("/admin/api/users/" + userId),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(opsToken)),
        Map.class
    );
    assertThat(opsUser.getStatusCode().value()).isEqualTo(200);
    Map opsUserRow = (Map) opsUser.getBody().get("user");
    assertThat(String.valueOf(opsUserRow.get("email"))).isEqualTo("u2@example.com");
    assertThat(opsUser.getBody().get("totalPaidCents")).isNotNull();
    assertThat(opsUser.getBody().get("userPiiVisible")).isEqualTo(true);

    // FINANCE: payments allowed + provider trade no visible + raw_body not redacted
    ResponseEntity<Map> finPayDetail = http.exchange(
        url("/admin/api/payments/" + paymentId),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(financeToken)),
        Map.class
    );
    assertThat(finPayDetail.getStatusCode().value()).isEqualTo(200);
    Map payment = (Map) finPayDetail.getBody().get("payment");
    assertThat(((Number) payment.get("amountCents")).intValue()).isGreaterThan(0);
    assertThat(String.valueOf(payment.get("providerTradeNo"))).isEqualTo("20260101000000000001");
    assertThat(finPayDetail.getBody().get("paymentSensitiveVisible")).isEqualTo(true);
    List events = (List) finPayDetail.getBody().get("events");
    assertThat(events).isNotEmpty();
    Map e0 = (Map) events.getFirst();
    String rawBody = String.valueOf(e0.get("rawBody"));
    assertThat(rawBody).isNotEqualTo("[REDACTED]");

    // FINANCE: orders forbidden
    ResponseEntity<Map> finOrders = http.exchange(
        url("/admin/api/orders?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(financeToken)),
        Map.class
    );
    assertThat(finOrders.getStatusCode().value()).isEqualTo(403);

    // AUDIT: support redacted, finance raw
    ResponseEntity<Map> supportAudit = http.exchange(
        url("/admin/api/audit-logs?page=0&size=10&action=TEST_DIFF"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportAudit.getStatusCode().value()).isEqualTo(200);
    List aItems = (List) supportAudit.getBody().get("items");
    assertThat(aItems).isNotEmpty();
    Map a0 = (Map) aItems.getFirst();
    String diff = String.valueOf(a0.get("diffJson"));
    assertThat(diff).doesNotContain("u2@example.com");
    assertThat(diff).contains("u***@e***.com");

    // AUDIT: fallback redaction for non-JSON
    ResponseEntity<Map> supportAuditText = http.exchange(
        url("/admin/api/audit-logs?page=0&size=10&action=TEST_DIFF_TEXT"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportAuditText.getStatusCode().value()).isEqualTo(200);
    List atItems = (List) supportAuditText.getBody().get("items");
    assertThat(atItems).isNotEmpty();
    Map at0 = (Map) atItems.getFirst();
    String diffText = String.valueOf(at0.get("diffJson"));
    assertThat(diffText).doesNotContain("u2@example.com");
    assertThat(diffText).contains("u***@e***.com");
    assertThat(diffText).contains("138****1234");

    ResponseEntity<Map> finAudit = http.exchange(
        url("/admin/api/audit-logs?page=0&size=10&action=TEST_DIFF"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(financeToken)),
        Map.class
    );
    assertThat(finAudit.getStatusCode().value()).isEqualTo(200);
    List faItems = (List) finAudit.getBody().get("items");
    assertThat(faItems).isNotEmpty();
    Map fa0 = (Map) faItems.getFirst();
    String fDiff = String.valueOf(fa0.get("diffJson"));
    assertThat(fDiff).contains("u2@example.com");

    // admin-users permissions boundary
    ResponseEntity<Map> opsAdminUsers = http.exchange(
        url("/admin/api/admin-users?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(opsToken)),
        Map.class
    );
    assertThat(opsAdminUsers.getStatusCode().value()).isEqualTo(403);
    ResponseEntity<Map> finAdminUsers = http.exchange(
        url("/admin/api/admin-users?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(financeToken)),
        Map.class
    );
    assertThat(finAdminUsers.getStatusCode().value()).isEqualTo(403);
    ResponseEntity<Map> supportAdminUsers = http.exchange(
        url("/admin/api/admin-users?page=0&size=5"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(supportToken)),
        Map.class
    );
    assertThat(supportAdminUsers.getStatusCode().value()).isEqualTo(403);

    ResponseEntity<Map> adminAdminUsers = http.exchange(
        url("/admin/api/admin-users?page=0&size=10"),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(adminToken)),
        Map.class
    );
    assertThat(adminAdminUsers.getStatusCode().value()).isEqualTo(200);
    List adminItems = (List) adminAdminUsers.getBody().get("items");
    assertThat(adminItems).isNotEmpty();

    // ADMIN: can read payments + orders + users all OK
    ResponseEntity<Map> adminOrders = http.exchange(
        url("/admin/api/orders/" + orderId),
        HttpMethod.GET,
        new HttpEntity<>(null, jsonAuth(adminToken)),
        Map.class
    );
    assertThat(adminOrders.getStatusCode().value()).isEqualTo(200);
    Map ord = (Map) adminOrders.getBody().get("order");
    assertThat(((Number) ord.get("amountCents")).intValue()).isGreaterThan(0);
    assertThat(String.valueOf(ord.get("receiverPhone"))).isEqualTo("13812341234");
  }
}

