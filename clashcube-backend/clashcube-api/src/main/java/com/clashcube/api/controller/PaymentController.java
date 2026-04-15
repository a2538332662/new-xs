package com.clashcube.api.controller;

import com.clashcube.api.dto.CreatePaymentRequest;
import com.clashcube.api.dto.CreatePaymentResponse;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.clashcube.api.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
public class PaymentController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final ObjectProvider<TransactionTemplate> transactionTemplateProvider;

  public PaymentController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      ObjectProvider<TransactionTemplate> transactionTemplateProvider
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.transactionTemplateProvider = transactionTemplateProvider;
  }

  @PostMapping("/api/payments")
  public ResponseEntity<?> createPayment(@Valid @RequestBody CreatePaymentRequest req, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    TransactionTemplate tx = transactionTemplateProvider.getIfAvailable();
    if (tx == null) {
      return createPaymentWithoutTx(jdbcTemplate, userId, req);
    }
    return tx.execute(status -> createPaymentWithoutTx(jdbcTemplate, userId, req));
  }

  private ResponseEntity<?> createPaymentWithoutTx(JdbcTemplate jdbcTemplate, long userId, CreatePaymentRequest req) {
    String channel = req.channel().trim().toLowerCase(Locale.ROOT);

    OrderRow order;
    try {
      order = jdbcTemplate.queryForObject(
          "SELECT id, order_no, status, amount_cents, currency FROM orders WHERE id = ? AND user_id = ?",
          (rs, rowNum) -> new OrderRow(
              rs.getLong("id"),
              rs.getString("order_no"),
              rs.getString("status"),
              rs.getInt("amount_cents"),
              rs.getString("currency")
          ),
          req.orderId(),
          userId
      );
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "ORDER_NOT_FOUND"
      ));
    }

    if (!"PENDING_PAY".equals(order.status())) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
          "error", "ORDER_NOT_PAYABLE",
          "status", order.status()
      ));
    }

    // Idempotency: same order+channel returns existing payment if present.
    try {
      PaymentRow existing = jdbcTemplate.queryForObject(
          "SELECT id, payment_no, status, amount_cents, currency FROM payments WHERE order_id = ? AND user_id = ? AND channel = ? ORDER BY id DESC LIMIT 1",
          (rs, rowNum) -> new PaymentRow(
              rs.getLong("id"),
              rs.getString("payment_no"),
              rs.getString("status"),
              rs.getInt("amount_cents"),
              rs.getString("currency")
          ),
          order.id(),
          userId,
          channel
      );
      if (existing != null) {
        return ResponseEntity.ok(new CreatePaymentResponse(
            existing.id(),
            existing.paymentNo(),
            existing.status(),
            existing.amountCents(),
            existing.currency()
        ));
      }
    } catch (EmptyResultDataAccessException ignored) {
      // no existing payment
    }

    SimpleJdbcInsert insertPayment = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("payments")
        .usingColumns(
            "user_id",
            "payment_no",
            "order_id",
            "channel",
            "status",
            "amount_cents",
            "currency"
        )
        .usingGeneratedKeyColumns("id");

    Number paymentId = null;
    String paymentNo = null;
    for (int i = 0; i < 3; i++) {
      paymentNo = "PAY" + UUID.randomUUID().toString().replace("-", "");
      try {
        paymentId = insertPayment.executeAndReturnKey(Map.of(
            "user_id", userId,
            "payment_no", paymentNo,
            "order_id", order.id(),
            "channel", channel,
            "status", "CREATED",
            "amount_cents", order.amountCents(),
            "currency", order.currency()
        ));
        break;
      } catch (DuplicateKeyException e) {
        // retry
      }
    }

    if (paymentId == null || paymentNo == null) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
          "error", "PAYMENT_CREATE_FAILED"
      ));
    }

    return ResponseEntity.ok(new CreatePaymentResponse(
        paymentId.longValue(),
        paymentNo,
        "CREATED",
        order.amountCents(),
        order.currency()
    ));
  }

  private record OrderRow(long id, String orderNo, String status, int amountCents, String currency) {}
  private record PaymentRow(long id, String paymentNo, String status, int amountCents, String currency) {}
}

