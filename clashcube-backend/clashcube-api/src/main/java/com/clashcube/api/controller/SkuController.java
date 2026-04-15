package com.clashcube.api.controller;

import com.clashcube.api.dto.SkuDto;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SkuController {
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public SkuController(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @GetMapping("/api/skus")
  public ResponseEntity<?> listSkus() {
    JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    if (jdbcTemplate == null) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
          "status", "disabled",
          "reason", "no JdbcTemplate (DB not configured / nodb profile)"
      ));
    }

    List<SkuDto> skus = jdbcTemplate.query(
        "SELECT id, sku_code, name, color, storage, price_cents, currency, active FROM skus ORDER BY id ASC",
        new SkuRowMapper()
    );
    return ResponseEntity.ok(skus);
  }

  private static class SkuRowMapper implements RowMapper<SkuDto> {
    @Override
    public SkuDto mapRow(ResultSet rs, int rowNum) throws SQLException {
      return new SkuDto(
          rs.getLong("id"),
          rs.getString("sku_code"),
          rs.getString("name"),
          rs.getString("color"),
          rs.getString("storage"),
          rs.getInt("price_cents"),
          rs.getString("currency"),
          rs.getBoolean("active")
      );
    }
  }
}

