package com.clashcube.api.admin.security;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AdminPermissionMatrix {
  public static final String DASHBOARD_READ = "DASHBOARD_READ";
  public static final String ORDER_READ = "ORDER_READ";
  public static final String ORDER_WRITE = "ORDER_WRITE";
  public static final String PAYMENT_READ = "PAYMENT_READ";
  /** 支付渠道单号、回调原文等敏感字段 */
  public static final String PAYMENT_SENSITIVE_READ = "PAYMENT_SENSITIVE_READ";
  public static final String USER_READ = "USER_READ";
  /** 用户邮箱、资金类汇总等 */
  public static final String USER_PII_READ = "USER_PII_READ";
  public static final String AUDIT_READ = "AUDIT_READ";
  /** 审计 diff_json 明文（包含敏感字段） */
  public static final String AUDIT_SENSITIVE_READ = "AUDIT_SENSITIVE_READ";
  public static final String ADMIN_USER_MANAGE = "ADMIN_USER_MANAGE";
  public static final String SKU_READ = "SKU_READ";
  public static final String SKU_WRITE = "SKU_WRITE";
  public static final String OPS_METRICS_READ = "OPS_METRICS_READ";
  /** 订单/支付金额等资金字段 */
  public static final String AMOUNT_READ = "AMOUNT_READ";

  public static Set<String> resolvePermissions(List<String> roleCodes) {
    Set<String> out = new HashSet<>();
    if (roleCodes == null) return out;
    for (String role : roleCodes) {
      if (role == null) continue;
      switch (role.toUpperCase()) {
        case "ADMIN" -> out.addAll(Set.of(
            DASHBOARD_READ, ORDER_READ, ORDER_WRITE, PAYMENT_READ, PAYMENT_SENSITIVE_READ,
            USER_READ, USER_PII_READ,
            AUDIT_READ, AUDIT_SENSITIVE_READ,
            ADMIN_USER_MANAGE, SKU_READ, SKU_WRITE, OPS_METRICS_READ,
            AMOUNT_READ
        ));
        case "OPS" -> out.addAll(Set.of(
            DASHBOARD_READ, ORDER_READ, ORDER_WRITE, USER_READ, USER_PII_READ,
            AUDIT_READ,
            SKU_READ, SKU_WRITE, OPS_METRICS_READ,
            AMOUNT_READ
        ));
        case "SUPPORT" -> out.addAll(Set.of(
            DASHBOARD_READ, ORDER_READ, USER_READ, AUDIT_READ
        ));
        case "FINANCE" -> out.addAll(Set.of(
            DASHBOARD_READ, PAYMENT_READ, PAYMENT_SENSITIVE_READ,
            AUDIT_READ, AUDIT_SENSITIVE_READ,
            OPS_METRICS_READ,
            AMOUNT_READ
        ));
        default -> { }
      }
    }
    return out;
  }
}
