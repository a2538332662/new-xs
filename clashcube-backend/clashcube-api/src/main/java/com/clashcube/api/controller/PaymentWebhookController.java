package com.clashcube.api.controller;

import com.clashcube.api.dto.MockPaymentWebhookRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.clashcube.api.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
public class PaymentWebhookController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final ObjectProvider<TransactionTemplate> transactionTemplateProvider;

  public PaymentWebhookController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      ObjectProvider<TransactionTemplate> transactionTemplateProvider
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.transactionTemplateProvider = transactionTemplateProvider;
  }

  @PostMapping("/api/payments/webhook/mock")
  public ResponseEntity<?> mockPaid(@Valid @RequestBody MockPaymentWebhookRequest req, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    TransactionTemplate tx = transactionTemplateProvider.getIfAvailable();
    if (tx == null) {
      return mockPaidWithoutTx(jdbcTemplate, userId, req);
    }
    return tx.execute(status -> mockPaidWithoutTx(jdbcTemplate, userId, req));
  }

  private ResponseEntity<?> mockPaidWithoutTx(JdbcTemplate jdbcTemplate, long userId, MockPaymentWebhookRequest req) {
    PaymentRow pay;
    try {
      pay = jdbcTemplate.queryForObject(
          "SELECT id, order_id, status FROM payments WHERE id = ? AND user_id = ?",
          (rs, rowNum) -> new PaymentRow(
              rs.getLong("id"),
              rs.getLong("order_id"),
              rs.getString("status")
          ),
          req.paymentId(),
          userId
      );
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "PAYMENT_NOT_FOUND"
      ));
    }

    try {
      jdbcTemplate.update(
          "INSERT INTO payment_events (payment_id, event_id, event_type, raw_body) VALUES (?, ?, ?, ?)",
          pay.id(),
          req.eventId(),
          "MOCK_PAID",
          "{\"providerTradeNo\":\"" + req.providerTradeNo() + "\"}"
      );
    } catch (DuplicateKeyException e) {
      // Idempotent: same eventId already processed.
      return ResponseEntity.ok(Map.of(
          "status", "ok",
          "idempotent", true,
          "time", Instant.now().toString()
      ));
    }

    jdbcTemplate.update(
        "UPDATE payments SET status = ?, provider_trade_no = ? WHERE id = ?",
        "PAID",
        req.providerTradeNo(),
        pay.id()
    );
    jdbcTemplate.update(
        "UPDATE orders SET status = ?, shipping_status = 'PENDING_SHIP' WHERE id = ?",
        "PAID",
        pay.orderId()
    );

    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "time", Instant.now().toString()
    ));
  }

  private record PaymentRow(long id, long orderId, String status) {}
}

