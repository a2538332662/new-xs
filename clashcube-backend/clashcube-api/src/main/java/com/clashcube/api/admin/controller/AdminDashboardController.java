package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/dashboard")
public class AdminDashboardController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminDashboardController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @GetMapping("/stats")
  public ResponseEntity<?> stats(@AuthenticationPrincipal AdminPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.DASHBOARD_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    Long totalOrders = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders", Long.class);
    Long pendingPay = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE status='PENDING_PAY'", Long.class);
    Long pendingShip = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE status='PAID' AND shipping_status='PENDING_SHIP'", Long.class);
    Long shipped = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE shipping_status='SHIPPED'", Long.class);
    Long users = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
    Long totalPayments = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payments", Long.class);
    Long paidPayments = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payments WHERE status='PAID'", Long.class);
    Long revenueCents = jdbcTemplate.queryForObject("SELECT COALESCE(SUM(amount_cents),0) FROM orders WHERE status='PAID'", Long.class);

    return ResponseEntity.ok(Map.of(
        "totalOrders", totalOrders == null ? 0 : totalOrders,
        "pendingPayOrders", pendingPay == null ? 0 : pendingPay,
        "pendingShipOrders", pendingShip == null ? 0 : pendingShip,
        "shippingOrders", shipped == null ? 0 : shipped,
        "users", users == null ? 0 : users,
        "payments", totalPayments == null ? 0 : totalPayments,
        "paidPayments", paidPayments == null ? 0 : paidPayments,
        "revenueCents", revenueCents == null ? 0 : revenueCents
    ));
  }

  public record TrendPoint(String bucket, String label, long orders, long paidPayments, long revenueCents) {}
  public record TrendResponse(String range, List<TrendPoint> points) {}
  public record DistributionItem(String key, long value) {}
  public record DistributionResponse(List<DistributionItem> orderStatus, List<DistributionItem> paymentChannels) {}
  public record ComparisonMetric(String key, long current, long previous) {}
  public record ComparisonResponse(String range, List<ComparisonMetric> metrics) {}

  @GetMapping("/trends")
  public ResponseEntity<?> trends(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "range", defaultValue = "day") String range,
      @RequestParam(value = "startDate", required = false) String startDate,
      @RequestParam(value = "endDate", required = false) String endDate
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.DASHBOARD_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    String r = normalizeRange(range);
    Window window = resolveWindow(r, startDate, endDate);
    List<String> buckets = buildBuckets(window.range(), window.start(), window.endExclusive());
    Map<String, TrendPoint> map = new HashMap<>();
    for (String b : buckets) {
      map.put(b, new TrendPoint(b, displayLabel(window.range(), b), 0, 0, 0));
    }

    // Orders count by created_at
    for (Map<String, Object> row : jdbcTemplate.queryForList(
        "SELECT created_at FROM orders WHERE created_at >= ? AND created_at < ?",
        Timestamp.valueOf(window.start()),
        Timestamp.valueOf(window.endExclusive())
    )) {
      Timestamp ts = (Timestamp) row.get("created_at");
      if (ts == null) continue;
      String b = toBucket(window.range(), ts.toLocalDateTime());
      TrendPoint old = map.get(b);
      if (old == null) continue;
      map.put(b, new TrendPoint(old.bucket(), old.label(), old.orders() + 1, old.paidPayments(), old.revenueCents()));
    }

    // Paid payments + revenue by updated_at
    for (Map<String, Object> row : jdbcTemplate.queryForList(
        "SELECT updated_at, amount_cents FROM payments WHERE status='PAID' AND updated_at >= ? AND updated_at < ?",
        Timestamp.valueOf(window.start()),
        Timestamp.valueOf(window.endExclusive())
    )) {
      Timestamp ts = (Timestamp) row.get("updated_at");
      Number amount = (Number) row.get("amount_cents");
      if (ts == null) continue;
      String b = toBucket(window.range(), ts.toLocalDateTime());
      TrendPoint old = map.get(b);
      if (old == null) continue;
      map.put(b, new TrendPoint(
          old.bucket(),
          old.label(),
          old.orders(),
          old.paidPayments() + 1,
          old.revenueCents() + (amount == null ? 0 : amount.longValue())
      ));
    }

    List<TrendPoint> out = new ArrayList<>();
    for (String b : buckets) out.add(map.get(b));
    return ResponseEntity.ok(new TrendResponse(window.range(), out));
  }

  @GetMapping("/distributions")
  public ResponseEntity<?> distributions(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "range", defaultValue = "month") String range,
      @RequestParam(value = "startDate", required = false) String startDate,
      @RequestParam(value = "endDate", required = false) String endDate
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.DASHBOARD_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    Window window = resolveWindow(normalizeRange(range), startDate, endDate);
    List<DistributionItem> orderStatus = new ArrayList<>();
    for (Map<String, Object> row : jdbcTemplate.queryForList(
        "SELECT status, COUNT(*) c FROM orders WHERE created_at >= ? AND created_at < ? GROUP BY status ORDER BY c DESC",
        Timestamp.valueOf(window.start()),
        Timestamp.valueOf(window.endExclusive())
    )) {
      String key = String.valueOf(row.get("status"));
      Number c = (Number) row.get("c");
      orderStatus.add(new DistributionItem(key, c == null ? 0 : c.longValue()));
    }
    List<DistributionItem> paymentChannels = new ArrayList<>();
    for (Map<String, Object> row : jdbcTemplate.queryForList(
        "SELECT channel, COUNT(*) c FROM payments WHERE created_at >= ? AND created_at < ? GROUP BY channel ORDER BY c DESC",
        Timestamp.valueOf(window.start()),
        Timestamp.valueOf(window.endExclusive())
    )) {
      String key = String.valueOf(row.get("channel"));
      Number c = (Number) row.get("c");
      paymentChannels.add(new DistributionItem(key, c == null ? 0 : c.longValue()));
    }
    return ResponseEntity.ok(new DistributionResponse(orderStatus, paymentChannels));
  }

  @GetMapping("/comparisons")
  public ResponseEntity<?> comparisons(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "range", defaultValue = "day") String range,
      @RequestParam(value = "startDate", required = false) String startDate,
      @RequestParam(value = "endDate", required = false) String endDate
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.DASHBOARD_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    Window current = resolveWindow(normalizeRange(range), startDate, endDate);
    long spanDays = Math.max(1, ChronoUnit.DAYS.between(current.start().toLocalDate(), current.endExclusive().toLocalDate()));
    Window previous = new Window(
        current.range(),
        current.start().minusDays(spanDays),
        current.start()
    );
    long curOrders = countByTime(jdbcTemplate, "orders", "created_at", current.start(), current.endExclusive(), null);
    long prevOrders = countByTime(jdbcTemplate, "orders", "created_at", previous.start(), previous.endExclusive(), null);
    long curPaidPayments = countByTime(jdbcTemplate, "payments", "updated_at", current.start(), current.endExclusive(), "status='PAID'");
    long prevPaidPayments = countByTime(jdbcTemplate, "payments", "updated_at", previous.start(), previous.endExclusive(), "status='PAID'");
    long curRevenue = sumByTime(jdbcTemplate, "payments", "updated_at", "amount_cents", current.start(), current.endExclusive(), "status='PAID'");
    long prevRevenue = sumByTime(jdbcTemplate, "payments", "updated_at", "amount_cents", previous.start(), previous.endExclusive(), "status='PAID'");

    return ResponseEntity.ok(new ComparisonResponse(current.range(), List.of(
        new ComparisonMetric("orders", curOrders, prevOrders),
        new ComparisonMetric("paidPayments", curPaidPayments, prevPaidPayments),
        new ComparisonMetric("revenueCents", curRevenue, prevRevenue)
    )));
  }

  private static String normalizeRange(String range) {
    if (range == null) return "day";
    String r = range.trim().toLowerCase();
    return switch (r) {
      case "day", "week", "month", "year" -> r;
      default -> "day";
    };
  }

  private static long countByTime(
      JdbcTemplate jdbcTemplate,
      String table,
      String tsCol,
      LocalDateTime start,
      LocalDateTime endExclusive,
      String extraWhere
  ) {
    String where = tsCol + " >= ? AND " + tsCol + " < ?";
    if (extraWhere != null && !extraWhere.isBlank()) where += " AND " + extraWhere;
    Long c = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM " + table + " WHERE " + where,
        Long.class,
        Timestamp.valueOf(start),
        Timestamp.valueOf(endExclusive)
    );
    return c == null ? 0 : c;
  }

  private static long sumByTime(
      JdbcTemplate jdbcTemplate,
      String table,
      String tsCol,
      String sumCol,
      LocalDateTime start,
      LocalDateTime endExclusive,
      String extraWhere
  ) {
    String where = tsCol + " >= ? AND " + tsCol + " < ?";
    if (extraWhere != null && !extraWhere.isBlank()) where += " AND " + extraWhere;
    Long c = jdbcTemplate.queryForObject(
        "SELECT COALESCE(SUM(" + sumCol + "),0) FROM " + table + " WHERE " + where,
        Long.class,
        Timestamp.valueOf(start),
        Timestamp.valueOf(endExclusive)
    );
    return c == null ? 0 : c;
  }

  private record Window(String range, LocalDateTime start, LocalDateTime endExclusive) {}

  private static Window resolveWindow(String range, String startDate, String endDate) {
    if (startDate != null && !startDate.isBlank() && endDate != null && !endDate.isBlank()) {
      LocalDate s = LocalDate.parse(startDate.trim());
      LocalDate e = LocalDate.parse(endDate.trim());
      if (e.isBefore(s)) {
        LocalDate t = s;
        s = e;
        e = t;
      }
      if (e.isAfter(s.plusDays(90))) {
        e = s.plusDays(90);
      }
      return new Window("custom", s.atStartOfDay(), e.plusDays(1).atStartOfDay());
    }
    LocalDateTime start = startTime(range);
    return new Window(range, start, LocalDateTime.now().plusHours(1));
  }

  private static LocalDateTime startTime(String range) {
    LocalDateTime now = LocalDateTime.now();
    return switch (range) {
      case "day" -> now.minusHours(23).withMinute(0).withSecond(0).withNano(0);
      case "week" -> LocalDate.now().minusDays(6).atStartOfDay();
      case "month" -> LocalDate.now().minusDays(29).atStartOfDay();
      case "year" -> LocalDate.now().withDayOfMonth(1).minusMonths(11).atStartOfDay();
      default -> now.minusHours(23).withMinute(0).withSecond(0).withNano(0);
    };
  }

  private static List<String> buildBuckets(String range, LocalDateTime start, LocalDateTime endExclusive) {
    List<String> out = new ArrayList<>();
    switch (range) {
      case "day" -> {
        LocalDateTime s = start.withMinute(0).withSecond(0).withNano(0);
        for (int i = 0; i < 24; i++) out.add(toBucket(range, s.plusHours(i)));
      }
      case "week" -> {
        LocalDate s = start.toLocalDate();
        for (int i = 0; i < 7; i++) out.add(toBucket(range, s.plusDays(i).atStartOfDay()));
      }
      case "month" -> {
        LocalDate s = start.toLocalDate();
        for (int i = 0; i < 30; i++) out.add(toBucket(range, s.plusDays(i).atStartOfDay()));
      }
      case "year" -> {
        YearMonth ym = YearMonth.from(start);
        for (int i = 0; i < 12; i++) {
          YearMonth y = ym.plusMonths(i);
          out.add(y.getYear() + "-" + String.format("%02d", y.getMonthValue()));
        }
      }
      case "custom" -> {
        LocalDate s = start.toLocalDate();
        LocalDate e = endExclusive.toLocalDate().minusDays(1);
        long days = Math.max(1, ChronoUnit.DAYS.between(s, e) + 1L);
        for (int i = 0; i < days; i++) {
          out.add(toBucket(range, s.plusDays(i).atStartOfDay()));
        }
      }
      default -> { }
    }
    return out;
  }

  private static String toBucket(String range, LocalDateTime t) {
    return switch (range) {
      case "day" -> t.toLocalDate() + " " + String.format("%02d", t.getHour());
      case "week", "month" -> t.toLocalDate().toString();
      case "year" -> t.getYear() + "-" + String.format("%02d", t.getMonthValue());
      case "custom" -> t.toLocalDate().toString();
      default -> t.toLocalDate().toString();
    };
  }

  private static String displayLabel(String range, String bucket) {
    return switch (range) {
      case "day" -> bucket.substring(bucket.length() - 2) + ":00";
      case "week", "month" -> {
        LocalDate d = LocalDate.parse(bucket);
        yield d.getMonthValue() + "/" + d.getDayOfMonth();
      }
      case "year" -> {
        String[] p = bucket.split("-");
        yield p[1] + "月";
      }
      case "custom" -> {
        LocalDate d = LocalDate.parse(bucket);
        yield d.getMonthValue() + "/" + d.getDayOfMonth();
      }
      default -> bucket;
    };
  }
}

