package com.clashcube.api.controller;

import com.clashcube.api.dto.OrderDto;
import com.clashcube.api.dto.ShipOrderRequest;
import jakarta.validation.Valid;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FulfillmentController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final String shipToken;

  public FulfillmentController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      @Value("${app.ship.token:}") String shipToken
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.shipToken = shipToken;
  }

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  private ResponseEntity<?> tokenError() {
    if (shipToken == null || shipToken.isBlank()) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "SHIP_API_NOT_CONFIGURED"
      ));
    }
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
        "error", "INVALID_SHIP_TOKEN"
    ));
  }

  private boolean validToken(String token) {
    return shipToken != null && !shipToken.isBlank() && token != null && shipToken.equals(token);
  }

  private OrderDto loadOrder(JdbcTemplate jdbcTemplate, long orderId) {
    return jdbcTemplate.queryForObject(
        "SELECT id, order_no, status, amount_cents, currency, receiver_name, receiver_phone, receiver_address, "
            + "shipping_status, carrier, tracking_no, shipped_at, delivered_at FROM orders WHERE id = ?",
        (rs, rowNum) -> new OrderDto(
            rs.getLong("id"),
            rs.getString("order_no"),
            rs.getString("status"),
            rs.getInt("amount_cents"),
            rs.getString("currency"),
            rs.getString("receiver_name"),
            rs.getString("receiver_phone"),
            rs.getString("receiver_address"),
            rs.getString("shipping_status"),
            rs.getString("carrier"),
            rs.getString("tracking_no"),
            ts(rs.getTimestamp("shipped_at")),
            ts(rs.getTimestamp("delivered_at"))
        ),
        orderId
    );
  }

  @GetMapping("/api/fulfillment/orders")
  public ResponseEntity<?> searchOrders(
      @RequestHeader(value = "X-Ship-Token", required = false) String token,
      @RequestParam(value = "orderId", required = false) Long orderId,
      @RequestParam(value = "orderNo", required = false) String orderNo,
      @RequestParam(value = "trackingNo", required = false) String trackingNo
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }
    if (!validToken(token)) return tokenError();

    try {
      if (orderId != null) {
        return ResponseEntity.ok(List.of(loadOrder(jdbcTemplate, orderId)));
      }
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.ok(List.of());
    }

    if (orderNo != null && !orderNo.isBlank()) {
      List<OrderDto> rows = jdbcTemplate.query(
          "SELECT id, order_no, status, amount_cents, currency, receiver_name, receiver_phone, receiver_address, "
              + "shipping_status, carrier, tracking_no, shipped_at, delivered_at FROM orders WHERE order_no LIKE ? ORDER BY id DESC LIMIT 50",
          (rs, rowNum) -> new OrderDto(
              rs.getLong("id"),
              rs.getString("order_no"),
              rs.getString("status"),
              rs.getInt("amount_cents"),
              rs.getString("currency"),
              rs.getString("receiver_name"),
              rs.getString("receiver_phone"),
              rs.getString("receiver_address"),
              rs.getString("shipping_status"),
              rs.getString("carrier"),
              rs.getString("tracking_no"),
              ts(rs.getTimestamp("shipped_at")),
              ts(rs.getTimestamp("delivered_at"))
          ),
          "%" + orderNo.trim() + "%"
      );
      return ResponseEntity.ok(rows);
    }

    if (trackingNo != null && !trackingNo.isBlank()) {
      List<OrderDto> rows = jdbcTemplate.query(
          "SELECT id, order_no, status, amount_cents, currency, receiver_name, receiver_phone, receiver_address, "
              + "shipping_status, carrier, tracking_no, shipped_at, delivered_at FROM orders WHERE tracking_no LIKE ? ORDER BY id DESC LIMIT 50",
          (rs, rowNum) -> new OrderDto(
              rs.getLong("id"),
              rs.getString("order_no"),
              rs.getString("status"),
              rs.getInt("amount_cents"),
              rs.getString("currency"),
              rs.getString("receiver_name"),
              rs.getString("receiver_phone"),
              rs.getString("receiver_address"),
              rs.getString("shipping_status"),
              rs.getString("carrier"),
              rs.getString("tracking_no"),
              ts(rs.getTimestamp("shipped_at")),
              ts(rs.getTimestamp("delivered_at"))
          ),
          "%" + trackingNo.trim() + "%"
      );
      return ResponseEntity.ok(rows);
    }

    return ResponseEntity.badRequest().body(Map.of(
        "error", "MISSING_QUERY"
    ));
  }

  @PostMapping("/api/fulfillment/ship")
  public ResponseEntity<?> ship(
      @RequestHeader(value = "X-Ship-Token", required = false) String token,
      @Valid @RequestBody ShipOrderRequest req
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    if (!validToken(token)) return tokenError();

    int updated = jdbcTemplate.update(
        "UPDATE orders SET shipping_status = 'SHIPPED', carrier = ?, tracking_no = ?, shipped_at = CURRENT_TIMESTAMP(3) "
            + "WHERE id = ? AND status = 'PAID' AND shipping_status = 'PENDING_SHIP'",
        req.carrier(),
        req.trackingNo(),
        req.orderId()
    );
    if (updated > 0) {
      return ResponseEntity.ok(loadOrder(jdbcTemplate, req.orderId()));
    }

    try {
      loadOrder(jdbcTemplate, req.orderId());
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "ORDER_NOT_FOUND"
      ));
    }

    return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
        "error", "ORDER_NOT_SHIPPABLE"
    ));
  }
}
