package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos;
import com.clashcube.api.admin.dto.AdminDtos.AddShippingEventRequest;
import com.clashcube.api.admin.dto.AdminDtos.AdminOrderDetail;
import com.clashcube.api.admin.dto.AdminDtos.AdminOrderRow;
import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.dto.AdminDtos.ShipRequest;
import com.clashcube.api.admin.dto.AdminDtos.ShippingEventDto;
import com.clashcube.api.admin.dto.AdminDtos.UpdateNoteRequest;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.service.AdminAuditService;
import com.clashcube.api.admin.util.AdminDataMasking;
import com.clashcube.api.dto.OrderItemDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/orders")
public class AdminOrdersController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final AdminAuditService audit;

  public AdminOrdersController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider, AdminAuditService audit) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.audit = audit;
  }

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "orderNo", required = false) String orderNo,
      @RequestParam(value = "trackingNo", required = false) String trackingNo,
      @RequestParam(value = "status", required = false) String status,
      @RequestParam(value = "shippingStatus", required = false) String shippingStatus,
      @RequestParam(value = "createdFrom", required = false) String createdFrom,
      @RequestParam(value = "createdTo", required = false) String createdTo,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (orderNo != null && !orderNo.isBlank()) {
      where.append(" AND o.order_no LIKE ? ");
      args.add("%" + orderNo.trim() + "%");
    }
    if (trackingNo != null && !trackingNo.isBlank()) {
      where.append(" AND o.tracking_no LIKE ? ");
      args.add("%" + trackingNo.trim() + "%");
    }
    if (status != null && !status.isBlank()) {
      where.append(" AND o.status = ? ");
      args.add(status.trim());
    }
    if (shippingStatus != null && !shippingStatus.isBlank()) {
      where.append(" AND o.shipping_status = ? ");
      args.add(shippingStatus.trim());
    }
    if (createdFrom != null && !createdFrom.isBlank()) {
      LocalDate from = LocalDate.parse(createdFrom.trim());
      where.append(" AND o.created_at >= ? ");
      args.add(Timestamp.valueOf(from.atStartOfDay()));
    }
    if (createdTo != null && !createdTo.isBlank()) {
      LocalDate to = LocalDate.parse(createdTo.trim());
      where.append(" AND o.created_at < ? ");
      args.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
    }

    Long total = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM orders o" + where,
        Long.class,
        args.toArray()
    );

    boolean pii = principal.hasPermission(AdminPermissionMatrix.USER_PII_READ);
    boolean amount = principal.hasPermission(AdminPermissionMatrix.AMOUNT_READ);
    List<AdminOrderRow> rows = jdbcTemplate.query(
        "SELECT o.id, o.order_no, o.user_id, o.status, o.shipping_status, o.carrier, o.tracking_no, o.amount_cents, o.currency, "
            + "o.receiver_name, o.receiver_phone, o.receiver_address, o.admin_note, o.created_at, o.updated_at, o.shipped_at, o.delivered_at "
            + "FROM orders o"
            + where
            + " ORDER BY o.id DESC LIMIT ? OFFSET ?",
        (rs, n) -> new AdminOrderRow(
            rs.getLong("id"),
            rs.getString("order_no"),
            rs.getObject("user_id") == null ? null : rs.getLong("user_id"),
            rs.getString("status"),
            rs.getString("shipping_status"),
            rs.getString("carrier"),
            rs.getString("tracking_no"),
            amount ? rs.getInt("amount_cents") : -1,
            rs.getString("currency"),
            pii ? rs.getString("receiver_name") : AdminDataMasking.maskName(rs.getString("receiver_name")),
            pii ? rs.getString("receiver_phone") : AdminDataMasking.maskPhone(rs.getString("receiver_phone")),
            pii ? rs.getString("receiver_address") : AdminDataMasking.maskAddress(rs.getString("receiver_address")),
            rs.getString("admin_note"),
            ts(rs.getTimestamp("created_at")),
            ts(rs.getTimestamp("updated_at")),
            ts(rs.getTimestamp("shipped_at")),
            ts(rs.getTimestamp("delivered_at"))
        ),
        concat(args, size, offset)
    );

    return ResponseEntity.ok(new PagedResponse<>(rows, total == null ? 0 : total, page, size));
  }

  @GetMapping("/{orderId}")
  public ResponseEntity<?> detail(@AuthenticationPrincipal AdminPrincipal principal, @PathVariable("orderId") long orderId) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    boolean pii = principal.hasPermission(AdminPermissionMatrix.USER_PII_READ);
    boolean amount = principal.hasPermission(AdminPermissionMatrix.AMOUNT_READ);
    try {
      AdminOrderRow order = jdbcTemplate.queryForObject(
          "SELECT o.id, o.order_no, o.user_id, o.status, o.shipping_status, o.carrier, o.tracking_no, o.amount_cents, o.currency, "
              + "o.receiver_name, o.receiver_phone, o.receiver_address, o.admin_note, o.created_at, o.updated_at, o.shipped_at, o.delivered_at "
              + "FROM orders o WHERE o.id = ?",
          (rs, n) -> new AdminOrderRow(
              rs.getLong("id"),
              rs.getString("order_no"),
              rs.getObject("user_id") == null ? null : rs.getLong("user_id"),
              rs.getString("status"),
              rs.getString("shipping_status"),
              rs.getString("carrier"),
              rs.getString("tracking_no"),
              amount ? rs.getInt("amount_cents") : -1,
              rs.getString("currency"),
              pii ? rs.getString("receiver_name") : AdminDataMasking.maskName(rs.getString("receiver_name")),
              pii ? rs.getString("receiver_phone") : AdminDataMasking.maskPhone(rs.getString("receiver_phone")),
              pii ? rs.getString("receiver_address") : AdminDataMasking.maskAddress(rs.getString("receiver_address")),
              rs.getString("admin_note"),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at")),
              ts(rs.getTimestamp("shipped_at")),
              ts(rs.getTimestamp("delivered_at"))
          ),
          orderId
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

      List<ShippingEventDto> events = jdbcTemplate.query(
          "SELECT id, status, location, message, event_time FROM order_shipping_events WHERE order_id = ? ORDER BY event_time ASC, id ASC",
          (rs, rowNum) -> new ShippingEventDto(
              rs.getLong("id"),
              rs.getString("status"),
              rs.getString("location"),
              rs.getString("message"),
              ts(rs.getTimestamp("event_time"))
          ),
          orderId
      );

      return ResponseEntity.ok(new AdminOrderDetail(order, items, events));
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ORDER_NOT_FOUND"));
    }
  }

  @PatchMapping("/{orderId}/note")
  public ResponseEntity<?> updateNote(
      @PathVariable("orderId") long orderId,
      @Valid @RequestBody UpdateNoteRequest req,
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest httpReq
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    String note = req == null ? null : req.note();
    if (note != null && note.length() > 512) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "NOTE_TOO_LONG"));
    }

    int updated = jdbcTemplate.update("UPDATE orders SET admin_note = ? WHERE id = ?", note, orderId);
    if (updated == 0) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ORDER_NOT_FOUND"));
    }
    audit.record(principal, httpReq, "ORDER_NOTE_UPDATE", "order", Long.toString(orderId), "{\"note\":" + json(note) + "}");
    return detail(principal, orderId);
  }

  @PostMapping("/{orderId}/ship")
  public ResponseEntity<?> ship(
      @PathVariable("orderId") long orderId,
      @Valid @RequestBody ShipRequest req,
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest httpReq
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (req == null || req.carrier() == null || req.carrier().isBlank() || req.trackingNo() == null || req.trackingNo().isBlank()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "INVALID_SHIP_REQUEST"));
    }

    int updated = jdbcTemplate.update(
        "UPDATE orders SET shipping_status = 'SHIPPED', carrier = ?, tracking_no = ?, shipped_at = CURRENT_TIMESTAMP(3) "
            + "WHERE id = ? AND status = 'PAID' AND shipping_status = 'PENDING_SHIP'",
        req.carrier().trim(),
        req.trackingNo().trim(),
        orderId
    );
    if (updated == 0) {
      Integer exists = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE id = ?", Integer.class, orderId);
      if (exists == null || exists == 0) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ORDER_NOT_FOUND"));
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "ORDER_NOT_SHIPPABLE"));
    }

    insertShippingEvent(jdbcTemplate, orderId, "SHIPPED", null, "已发货，运输中", Instant.now());
    audit.record(principal, httpReq, "ORDER_SHIP", "order", Long.toString(orderId),
        "{\"carrier\":" + json(req.carrier().trim()) + ",\"trackingNo\":" + json(req.trackingNo().trim()) + "}");
    return detail(principal, orderId);
  }

  @PostMapping("/{orderId}/shipping-events")
  public ResponseEntity<?> addShippingEvent(
      @PathVariable("orderId") long orderId,
      @Valid @RequestBody AddShippingEventRequest req,
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest httpReq
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (req == null || req.status() == null || req.status().isBlank()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "INVALID_EVENT"));
    }

    try {
      jdbcTemplate.queryForObject("SELECT id FROM orders WHERE id = ?", Long.class, orderId);
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ORDER_NOT_FOUND"));
    }

    Instant t = req.eventTime() == null ? Instant.now() : req.eventTime();
    insertShippingEvent(jdbcTemplate, orderId, req.status().trim(), req.location(), req.message(), t);
    audit.record(principal, httpReq, "ORDER_SHIPPING_EVENT_ADD", "order", Long.toString(orderId),
        "{\"status\":" + json(req.status().trim()) + ",\"time\":" + json(t.toString()) + "}");
    return detail(principal, orderId);
  }

  @PostMapping("/{orderId}/shipping-template")
  public ResponseEntity<?> applyShippingTemplate(
      @PathVariable("orderId") long orderId,
      @AuthenticationPrincipal AdminPrincipal principal,
      HttpServletRequest httpReq
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    }
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.ORDER_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }

    AdminOrderRow order;
    try {
      order = jdbcTemplate.queryForObject(
          "SELECT o.id, o.order_no, o.user_id, o.status, o.shipping_status, o.carrier, o.tracking_no, o.amount_cents, o.currency, "
              + "o.receiver_name, o.receiver_phone, o.receiver_address, o.admin_note, o.created_at, o.updated_at, o.shipped_at, o.delivered_at "
              + "FROM orders o WHERE o.id = ?",
          (rs, n) -> new AdminOrderRow(
              rs.getLong("id"),
              rs.getString("order_no"),
              rs.getObject("user_id") == null ? null : rs.getLong("user_id"),
              rs.getString("status"),
              rs.getString("shipping_status"),
              rs.getString("carrier"),
              rs.getString("tracking_no"),
              rs.getInt("amount_cents"),
              rs.getString("currency"),
              rs.getString("receiver_name"),
              rs.getString("receiver_phone"),
              rs.getString("receiver_address"),
              rs.getString("admin_note"),
              ts(rs.getTimestamp("created_at")),
              ts(rs.getTimestamp("updated_at")),
              ts(rs.getTimestamp("shipped_at")),
              ts(rs.getTimestamp("delivered_at"))
          ),
          orderId
      );
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "ORDER_NOT_FOUND"));
    }

    if (!"SHIPPED".equals(order.shippingStatus()) && !"DELIVERED".equals(order.shippingStatus())) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "ORDER_NOT_IN_TRANSIT"));
    }

    Instant now = Instant.now();
    insertShippingEvent(jdbcTemplate, orderId, "PICKED", "上海转运中心", "快件已揽收", now.minusSeconds(6 * 3600));
    insertShippingEvent(jdbcTemplate, orderId, "TRANSIT", "杭州转运中心", "快件运输中", now.minusSeconds(3 * 3600));
    insertShippingEvent(jdbcTemplate, orderId, "TRANSIT", "苏州分拨中心", "快件已到达分拨中心", now.minusSeconds(90 * 60));
    insertShippingEvent(jdbcTemplate, orderId, "DELIVERY", "目的地派送站", "快件派送中", now.minusSeconds(20 * 60));
    audit.record(principal, httpReq, "ORDER_SHIPPING_TEMPLATE_APPLY", "order", Long.toString(orderId), "{\"template\":\"default\"}");
    return detail(principal, orderId);
  }

  private void insertShippingEvent(JdbcTemplate jdbcTemplate, long orderId, String status, String location, String message, Instant time) {
    SimpleJdbcInsert insert = new SimpleJdbcInsert(jdbcTemplate)
        .withTableName("order_shipping_events")
        .usingColumns("order_id", "status", "location", "message", "event_time");
    Map<String, Object> row = new HashMap<>();
    row.put("order_id", orderId);
    row.put("status", status);
    row.put("location", location);
    row.put("message", message);
    row.put("event_time", Timestamp.from(time));
    insert.execute(row);
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }

  private static String json(String s) {
    if (s == null) return "null";
    return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}

