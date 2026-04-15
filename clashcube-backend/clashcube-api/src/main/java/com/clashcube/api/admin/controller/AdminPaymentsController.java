package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.util.AdminDataMasking;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/payments")
public class AdminPaymentsController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminPaymentsController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  public record PaymentRow(
      long id,
      Long userId,
      long orderId,
      String paymentNo,
      String channel,
      String status,
      int amountCents,
      String currency,
      String providerTradeNo,
      Instant createdAt,
      Instant updatedAt
  ) {}

  public record PaymentEventRow(
      long id,
      String eventId,
      String eventType,
      String rawBody,
      Instant createdAt
  ) {}

  public record PaymentDetailResponse(PaymentRow payment, List<PaymentEventRow> events, boolean paymentSensitiveVisible) {}

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "paymentNo", required = false) String paymentNo,
      @RequestParam(value = "orderId", required = false) Long orderId,
      @RequestParam(value = "status", required = false) String status,
      @RequestParam(value = "channel", required = false) String channel,
      @RequestParam(value = "createdFrom", required = false) String createdFrom,
      @RequestParam(value = "createdTo", required = false) String createdTo,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.PAYMENT_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (paymentNo != null && !paymentNo.isBlank()) { where.append(" AND p.payment_no LIKE ? "); args.add("%" + paymentNo.trim() + "%"); }
    if (orderId != null) { where.append(" AND p.order_id = ? "); args.add(orderId); }
    if (status != null && !status.isBlank()) { where.append(" AND p.status = ? "); args.add(status.trim()); }
    if (channel != null && !channel.isBlank()) { where.append(" AND p.channel = ? "); args.add(channel.trim()); }
    if (createdFrom != null && !createdFrom.isBlank()) {
      LocalDate from = LocalDate.parse(createdFrom.trim());
      where.append(" AND p.created_at >= ? ");
      args.add(Timestamp.valueOf(from.atStartOfDay()));
    }
    if (createdTo != null && !createdTo.isBlank()) {
      LocalDate to = LocalDate.parse(createdTo.trim());
      where.append(" AND p.created_at < ? ");
      args.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
    }

    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payments p" + where, Long.class, args.toArray());

    boolean sensitive = principal.hasPermission(AdminPermissionMatrix.PAYMENT_SENSITIVE_READ);
    boolean amount = principal.hasPermission(AdminPermissionMatrix.AMOUNT_READ);
    List<PaymentRow> rows = jdbcTemplate.query(
        "SELECT p.id,p.user_id,p.order_id,p.payment_no,p.channel,p.status,p.amount_cents,p.currency,p.provider_trade_no,p.created_at,p.updated_at "
            + "FROM payments p" + where + " ORDER BY p.id DESC LIMIT ? OFFSET ?",
        (rs, n) -> new PaymentRow(
            rs.getLong("id"),
            rs.getObject("user_id") == null ? null : rs.getLong("user_id"),
            rs.getLong("order_id"),
            rs.getString("payment_no"),
            rs.getString("channel"),
            rs.getString("status"),
            amount ? rs.getInt("amount_cents") : -1,
            rs.getString("currency"),
            rs.getString("provider_trade_no"),
            ts(rs.getTimestamp("created_at")),
            ts(rs.getTimestamp("updated_at"))
        ),
        concat(args, size, offset)
    );
    List<PaymentRow> outRows = rows.stream().map(r -> redactPaymentRow(r, sensitive)).collect(Collectors.toList());

    return ResponseEntity.ok(new PagedResponse<>(outRows, total == null ? 0 : total, page, size));
  }

  @GetMapping("/{paymentId}")
  public ResponseEntity<?> detail(@AuthenticationPrincipal AdminPrincipal principal, @PathVariable("paymentId") long paymentId) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.PAYMENT_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    try {
      PaymentRow p = jdbcTemplate.queryForObject(
          "SELECT id,user_id,order_id,payment_no,channel,status,amount_cents,currency,provider_trade_no,created_at,updated_at FROM payments WHERE id=?",
          (rs, n) -> new PaymentRow(
              rs.getLong("id"),
              rs.getObject("user_id") == null ? null : rs.getLong("user_id"),
              rs.getLong("order_id"),
              rs.getString("payment_no"),
              rs.getString("channel"),
              rs.getString("status"),
              rs.getInt("amount_cents"),
              rs.getString("currency"),
              rs.getString("provider_trade_no"),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at"))
          ),
          paymentId
      );

      boolean sensitive = principal.hasPermission(AdminPermissionMatrix.PAYMENT_SENSITIVE_READ);
      boolean amount = principal.hasPermission(AdminPermissionMatrix.AMOUNT_READ);
      if (!amount) {
        p = new PaymentRow(
            p.id(),
            p.userId(),
            p.orderId(),
            p.paymentNo(),
            p.channel(),
            p.status(),
            -1,
            p.currency(),
            p.providerTradeNo(),
            p.createdAt(),
            p.updatedAt()
        );
      }
      PaymentRow paymentOut = redactPaymentRow(p, sensitive);
      List<PaymentEventRow> events = jdbcTemplate.query(
          "SELECT id,event_id,event_type,raw_body,created_at FROM payment_events WHERE payment_id=? ORDER BY id DESC",
          (rs, n) -> new PaymentEventRow(
              rs.getLong("id"),
              rs.getString("event_id"),
              rs.getString("event_type"),
              rs.getString("raw_body"),
              ts(rs.getTimestamp("created_at"))
          ),
          paymentId
      );
      List<PaymentEventRow> eventsOut = events.stream().map(e -> redactPaymentEvent(e, sensitive)).collect(Collectors.toList());
      return ResponseEntity.ok(new PaymentDetailResponse(paymentOut, eventsOut, sensitive));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "PAYMENT_NOT_FOUND"));
    }
  }

  private static PaymentRow redactPaymentRow(PaymentRow r, boolean paymentSensitiveVisible) {
    if (paymentSensitiveVisible) {
      return r;
    }
    return new PaymentRow(
        r.id(),
        r.userId(),
        r.orderId(),
        r.paymentNo(),
        r.channel(),
        r.status(),
        r.amountCents(),
        r.currency(),
        AdminDataMasking.maskProviderTradeNo(r.providerTradeNo()),
        r.createdAt(),
        r.updatedAt()
    );
  }

  private static PaymentEventRow redactPaymentEvent(PaymentEventRow e, boolean paymentSensitiveVisible) {
    if (paymentSensitiveVisible) {
      return e;
    }
    return new PaymentEventRow(
        e.id(),
        e.eventId(),
        e.eventType(),
        AdminDataMasking.redactPaymentEventBody(e.rawBody()),
        e.createdAt()
    );
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }
}

