package com.clashcube.api.admin.controller;

import com.clashcube.api.admin.dto.AdminDtos.PagedResponse;
import com.clashcube.api.admin.security.AdminPermissionMatrix;
import com.clashcube.api.admin.security.AdminPrincipal;
import com.clashcube.api.admin.service.AdminAuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/api/skus")
public class AdminSkusController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;
  private final AdminAuditService audit;

  public AdminSkusController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider, AdminAuditService audit) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
    this.audit = audit;
  }

  public record SkuRow(
      long id,
      String skuCode,
      String name,
      String color,
      String storage,
      int priceCents,
      String currency,
      boolean active,
      Instant createdAt,
      Instant updatedAt
  ) {}

  public record UpdateSkuRequest(Integer priceCents, Boolean active) {}

  public record BatchUpdateSkuRequest(@NotEmpty List<Long> skuIds, Integer priceCents, Boolean active) {}

  private static Instant ts(Timestamp t) {
    return t == null ? null : t.toInstant();
  }

  @GetMapping
  public ResponseEntity<?> list(
      @AuthenticationPrincipal AdminPrincipal principal,
      @RequestParam(value = "q", required = false) String q,
      @RequestParam(value = "active", required = false) Boolean active,
      @RequestParam(value = "page", defaultValue = "0") int page,
      @RequestParam(value = "size", defaultValue = "20") int size
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.SKU_READ)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (size < 1) size = 20;
    if (size > 100) size = 100;
    if (page < 0) page = 0;
    int offset = page * size;
    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (q != null && !q.isBlank()) {
      where.append(" AND (sku_code LIKE ? OR name LIKE ?) ");
      args.add("%" + q.trim() + "%");
      args.add("%" + q.trim() + "%");
    }
    if (active != null) {
      where.append(" AND active = ? ");
      args.add(active ? 1 : 0);
    }
    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM skus" + where, Long.class, args.toArray());
    List<SkuRow> rows = jdbcTemplate.query(
        "SELECT id,sku_code,name,color,storage,price_cents,currency,active,created_at,updated_at FROM skus"
            + where + " ORDER BY id DESC LIMIT ? OFFSET ?",
        (rs, n) -> new SkuRow(
            rs.getLong("id"),
            rs.getString("sku_code"),
            rs.getString("name"),
            rs.getString("color"),
            rs.getString("storage"),
            rs.getInt("price_cents"),
            rs.getString("currency"),
            rs.getBoolean("active"),
            ts(rs.getTimestamp("created_at")),
            ts(rs.getTimestamp("updated_at"))
        ),
        concat(args, size, offset)
    );
    return ResponseEntity.ok(new PagedResponse<>(rows, total == null ? 0 : total, page, size));
  }

  @PatchMapping("/{skuId}")
  public ResponseEntity<?> update(
      @AuthenticationPrincipal AdminPrincipal principal,
      @PathVariable("skuId") long skuId,
      @Valid @RequestBody UpdateSkuRequest req,
      HttpServletRequest request
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.SKU_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (req == null || (req.priceCents() == null && req.active() == null)) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_SKU_UPDATE"));
    }
    if (req.priceCents() != null && req.priceCents() <= 0) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_PRICE"));
    }
    try {
      jdbcTemplate.queryForObject("SELECT id FROM skus WHERE id = ?", Long.class, skuId);
    } catch (EmptyResultDataAccessException e) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "SKU_NOT_FOUND"));
    }
    if (req.priceCents() != null) {
      jdbcTemplate.update("UPDATE skus SET price_cents = ? WHERE id = ?", req.priceCents(), skuId);
    }
    if (req.active() != null) {
      jdbcTemplate.update("UPDATE skus SET active = ? WHERE id = ?", req.active() ? 1 : 0, skuId);
    }
    audit.record(principal, request, "SKU_UPDATE", "sku", Long.toString(skuId),
        "{\"priceCents\":" + (req.priceCents() == null ? "null" : req.priceCents()) + ",\"active\":" + req.active() + "}");
    SkuRow row = jdbcTemplate.queryForObject(
        "SELECT id,sku_code,name,color,storage,price_cents,currency,active,created_at,updated_at FROM skus WHERE id = ?",
        (rs, n) -> new SkuRow(
            rs.getLong("id"),
            rs.getString("sku_code"),
            rs.getString("name"),
            rs.getString("color"),
            rs.getString("storage"),
            rs.getInt("price_cents"),
            rs.getString("currency"),
            rs.getBoolean("active"),
            ts(rs.getTimestamp("created_at")),
            ts(rs.getTimestamp("updated_at"))
        ),
        skuId
    );
    return ResponseEntity.ok(row);
  }

  @PatchMapping("/batch")
  public ResponseEntity<?> batchUpdate(
      @AuthenticationPrincipal AdminPrincipal principal,
      @Valid @RequestBody BatchUpdateSkuRequest req,
      HttpServletRequest request
  ) {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "DB_NOT_CONFIGURED"));
    if (principal == null || !principal.hasPermission(AdminPermissionMatrix.SKU_WRITE)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "PERMISSION_DENIED"));
    }
    if (req == null || req.skuIds() == null || req.skuIds().isEmpty() || (req.priceCents() == null && req.active() == null)) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_SKU_UPDATE"));
    }
    if (req.priceCents() != null && req.priceCents() <= 0) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_PRICE"));
    }
    List<Long> skuIds = req.skuIds().stream()
        .filter(id -> id != null && id > 0)
        .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), ArrayList::new));
    if (skuIds.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("error", "INVALID_SKU_IDS"));
    }

    String placeholders = skuIds.stream().map(id -> "?").collect(Collectors.joining(","));
    Long existCount = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM skus WHERE id IN (" + placeholders + ")",
        Long.class,
        skuIds.toArray()
    );
    if (existCount == null || existCount == 0) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "SKU_NOT_FOUND"));
    }

    List<Object> updateArgs = new ArrayList<>();
    String sql;
    if (req.priceCents() != null && req.active() != null) {
      sql = "UPDATE skus SET price_cents = ?, active = ? WHERE id IN (" + placeholders + ")";
      updateArgs.add(req.priceCents());
      updateArgs.add(req.active() ? 1 : 0);
    } else if (req.priceCents() != null) {
      sql = "UPDATE skus SET price_cents = ? WHERE id IN (" + placeholders + ")";
      updateArgs.add(req.priceCents());
    } else {
      sql = "UPDATE skus SET active = ? WHERE id IN (" + placeholders + ")";
      updateArgs.add(req.active() ? 1 : 0);
    }
    updateArgs.addAll(skuIds);
    int updated = jdbcTemplate.update(sql, updateArgs.toArray());

    audit.record(
        principal,
        request,
        "SKU_BATCH_UPDATE",
        "sku",
        String.valueOf(skuIds.size()),
        "{\"skuIds\":\"" + skuIds + "\",\"priceCents\":" + (req.priceCents() == null ? "null" : req.priceCents()) + ",\"active\":" + req.active() + ",\"updated\":" + updated + "}"
    );
    return ResponseEntity.ok(Map.of("updated", updated, "requested", skuIds.size()));
  }

  private static Object[] concat(List<Object> args, Object... tail) {
    Object[] out = new Object[args.size() + tail.length];
    for (int i = 0; i < args.size(); i++) out[i] = args.get(i);
    System.arraycopy(tail, 0, out, args.size(), tail.length);
    return out;
  }
}
