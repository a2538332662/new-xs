package com.clashcube.api.controller;

import com.clashcube.api.dto.CreateOrderRequest;
import com.clashcube.api.dto.CreateOrderResponse;
import com.clashcube.api.dto.OrderDetailDto;
import com.clashcube.api.dto.OrderDto;
import com.clashcube.api.dto.OrderItemDto;
import com.clashcube.api.dto.OrderLineRequest;
import jakarta.validation.Valid;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.clashcube.api.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
public class OrderController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final ObjectProvider<TransactionTemplate> transactionTemplateProvider;

  public OrderController(
      ObjectProvider<JdbcTemplate> jdbcTemplateProvider,
      ObjectProvider<TransactionTemplate> transactionTemplateProvider
  ) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.transactionTemplateProvider = transactionTemplateProvider;
  }

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  private static OrderDto mapOrderDto(ResultSet rs) throws SQLException {
    return new OrderDto(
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
    );
  }

  @GetMapping("/api/orders/{orderId}")
  public ResponseEntity<?> getOrder(@PathVariable("orderId") long orderId, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    try {
      OrderDto dto = jdbcTemplate.queryForObject(
          "SELECT id, order_no, status, amount_cents, currency, receiver_name, receiver_phone, receiver_address, "
              + "shipping_status, carrier, tracking_no, shipped_at, delivered_at FROM orders WHERE id = ? AND user_id = ?",
          (rs, rowNum) -> mapOrderDto(rs),
          orderId,
          userId
      );
      List<OrderItemDto> items = jdbcTemplate.query(
          "SELECT id, sku_id, sku_code, sku_name, unit_price_cents, quantity, line_amount_cents FROM order_items WHERE order_id = ? ORDER BY id",
          (rs, rowNum) -> new OrderItemDto(
              rs.getLong("id"),
              rs.getLong("sku_id"),
              rs.getString("sku_code"),
              rs.getString("sku_name"),
              rs.getInt("unit_price_cents"),
              rs.getInt("quantity"),
              rs.getInt("line_amount_cents")
          ),
          orderId
      );
      OrderDetailDto detail = new OrderDetailDto(
          dto.id(),
          dto.orderNo(),
          dto.status(),
          dto.amountCents(),
          dto.currency(),
          dto.receiverName(),
          dto.receiverPhone(),
          dto.receiverAddress(),
          dto.shippingStatus(),
          dto.carrier(),
          dto.trackingNo(),
          dto.shippedAt(),
          dto.deliveredAt(),
          items
      );
      return ResponseEntity.ok(detail);
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "ORDER_NOT_FOUND"
      ));
    }
  }

  @PostMapping("/api/orders/{orderId}/confirm-delivery")
  public ResponseEntity<?> confirmDelivery(@PathVariable("orderId") long orderId, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    int updated = jdbcTemplate.update(
        "UPDATE orders SET shipping_status = 'DELIVERED', delivered_at = CURRENT_TIMESTAMP(3) WHERE id = ? AND user_id = ? "
            + "AND status = 'PAID' AND shipping_status = 'SHIPPED'",
        orderId,
        userId
    );
    if (updated > 0) {
      return getOrder(orderId, principal);
    }

    Integer owned = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM orders WHERE id = ? AND user_id = ?",
        Integer.class,
        orderId,
        userId
    );
    if (owned == null || owned == 0) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "ORDER_NOT_FOUND"
      ));
    }
    return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
        "error", "DELIVERY_NOT_CONFIRMABLE"
    ));
  }

  @PostMapping("/api/orders/{orderId}/cancel")
  public ResponseEntity<?> cancelOrder(@PathVariable("orderId") long orderId, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    int updated = jdbcTemplate.update(
        "UPDATE orders SET status = 'CANCELLED' WHERE id = ? AND user_id = ? AND status = 'PENDING_PAY'",
        orderId,
        userId
    );
    if (updated > 0) {
      return getOrder(orderId, principal);
    }

    Integer owned = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM orders WHERE id = ? AND user_id = ?",
        Integer.class,
        orderId,
        userId
    );
    if (owned == null || owned == 0) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
          "error", "ORDER_NOT_FOUND"
      ));
    }
    return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
        "error", "ORDER_NOT_CANCELLABLE"
    ));
  }

  @GetMapping("/api/me/orders")
  public ResponseEntity<?> myOrders(@AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    List<OrderDto> orders = jdbcTemplate.query(
        "SELECT id, order_no, status, amount_cents, currency, receiver_name, receiver_phone, receiver_address, "
            + "shipping_status, carrier, tracking_no, shipped_at, delivered_at FROM orders WHERE user_id = ? ORDER BY id DESC LIMIT 50",
        (rs, rowNum) -> mapOrderDto(rs),
        userId
    );
    return ResponseEntity.ok(orders);
  }

  @PostMapping("/api/orders")
  public ResponseEntity<?> createOrder(@Valid @RequestBody CreateOrderRequest req, @AuthenticationPrincipal UserPrincipal principal) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "error", "DB_NOT_CONFIGURED"
      ));
    }

    long userId = principal.userId();
    TransactionTemplate tx = transactionTemplateProvider.getIfAvailable();
    if (tx == null) {
      return createOrderWithoutTx(jdbcTemplate, userId, req);
    }
    return tx.execute(status -> createOrderWithoutTx(jdbcTemplate, userId, req));
  }

  private ResponseEntity<?> createOrderWithoutTx(JdbcTemplate jdbcTemplate, long userId, CreateOrderRequest req) {
    Map<Long, Integer> merged = new LinkedHashMap<>();
    for (OrderLineRequest line : req.lines()) {
      merged.merge(line.skuId(), line.quantity(), Integer::sum);
    }

    List<ResolvedLine> resolved = new ArrayList<>();
    String currency = null;
    int amountCents = 0;

    for (Map.Entry<Long, Integer> e : merged.entrySet()) {
      long skuId = e.getKey();
      int qty = e.getValue();
      SkuRow sku;
      try {
        sku = jdbcTemplate.queryForObject(
            "SELECT id, sku_code, name, price_cents, currency, active FROM skus WHERE id = ?",
            (rs, rowNum) -> new SkuRow(
                rs.getLong("id"),
                rs.getString("sku_code"),
                rs.getString("name"),
                rs.getInt("price_cents"),
                rs.getString("currency"),
                rs.getBoolean("active")
            ),
            skuId
        );
      } catch (EmptyResultDataAccessException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
            "error", "SKU_NOT_FOUND",
            "skuId", skuId
        ));
      }

      if (!sku.active()) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
            "error", "SKU_INACTIVE",
            "skuId", skuId
        ));
      }

      if (currency == null) {
        currency = sku.currency();
      } else if (!currency.equals(sku.currency())) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
            "error", "ORDER_CURRENCY_MISMATCH"
        ));
      }

      int lineAmount = Math.multiplyExact(sku.priceCents(), qty);
      amountCents = Math.addExact(amountCents, lineAmount);
      resolved.add(new ResolvedLine(sku, qty, lineAmount));
    }

    String orderNo = "CC" + System.currentTimeMillis();

    SimpleJdbcInsert insertOrder = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("orders")
        .usingColumns(
            "user_id",
            "order_no",
            "status",
            "amount_cents",
            "currency",
            "receiver_name",
            "receiver_phone",
            "receiver_address"
        )
        .usingGeneratedKeyColumns("id");
    Number orderId = insertOrder.executeAndReturnKey(Map.of(
        "user_id", userId,
        "order_no", orderNo,
        "status", "PENDING_PAY",
        "amount_cents", amountCents,
        "currency", currency,
        "receiver_name", req.receiverName(),
        "receiver_phone", req.receiverPhone(),
        "receiver_address", req.receiverAddress()
    ));

    SimpleJdbcInsert insertItem = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("order_items")
        .usingColumns(
            "order_id",
            "sku_id",
            "sku_code",
            "sku_name",
            "unit_price_cents",
            "quantity",
            "line_amount_cents"
        )
        .usingGeneratedKeyColumns("id");

    for (ResolvedLine rl : resolved) {
      SkuRow sku = rl.sku();
      insertItem.execute(Map.of(
          "order_id", orderId.longValue(),
          "sku_id", sku.id(),
          "sku_code", sku.skuCode(),
          "sku_name", sku.name(),
          "unit_price_cents", sku.priceCents(),
          "quantity", rl.quantity(),
          "line_amount_cents", rl.lineAmountCents()
      ));
    }

    return ResponseEntity.ok(new CreateOrderResponse(
        orderId.longValue(),
        orderNo,
        "PENDING_PAY",
        amountCents,
        currency
    ));
  }

  private record SkuRow(long id, String skuCode, String name, int priceCents, String currency, boolean active) {}

  private record ResolvedLine(SkuRow sku, int quantity, int lineAmountCents) {}
}
