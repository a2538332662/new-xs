package com.clashcube.api.admin.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AdminDataMasking {
  private AdminDataMasking() {}

  /** 邮箱：保留本地首字符 + 域名首字符与 TLD，中间脱敏 */
  public static String maskEmail(String email) {
    if (email == null || email.isBlank()) {
      return email;
    }
    String e = email.trim();
    int at = e.indexOf('@');
    if (at < 1) {
      return "***";
    }
    String local = e.substring(0, at);
    String domain = e.substring(at + 1);
    if (domain.isBlank()) {
      return "***";
    }
    String localPart = local.length() <= 1 ? "*" : local.charAt(0) + "***";
    int dot = domain.lastIndexOf('.');
    if (dot > 0 && dot < domain.length() - 1) {
      String name = domain.substring(0, dot);
      String tld = domain.substring(dot);
      String dom = name.length() <= 1 ? "***" : name.charAt(0) + "***";
      return localPart + "@" + dom + tld;
    }
    return localPart + "@***";
  }

  /** 渠道单号：仅保留首尾各 4 位 */
  public static String maskProviderTradeNo(String tradeNo) {
    if (tradeNo == null || tradeNo.isBlank()) {
      return null;
    }
    String s = tradeNo.trim();
    if (s.length() <= 8) {
      return "****";
    }
    return s.substring(0, 4) + "****" + s.substring(s.length() - 4);
  }

  public static String redactPaymentEventBody(String rawBody) {
    if (rawBody == null || rawBody.isBlank()) {
      return null;
    }
    return "[REDACTED]";
  }

  /** 手机号：保留前 3 后 4 */
  public static String maskPhone(String phone) {
    if (phone == null || phone.isBlank()) return phone;
    String p = phone.trim();
    if (p.length() <= 7) return "***";
    return p.substring(0, 3) + "****" + p.substring(p.length() - 4);
  }

  /** 地址：只保留前 6 个字符 */
  public static String maskAddress(String address) {
    if (address == null || address.isBlank()) return address;
    String a = address.trim();
    int keep = Math.min(6, a.length());
    return a.substring(0, keep) + "…";
  }

  /** 姓名：保留首字 */
  public static String maskName(String name) {
    if (name == null || name.isBlank()) return name;
    String n = name.trim();
    if (n.length() <= 1) return "*";
    return n.substring(0, 1) + "**";
  }

  private static final Pattern EMAIL_RE = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
  private static final Pattern PHONE_RE = Pattern.compile("(?<!\\d)(1\\d{10})(?!\\d)");
  private static final ObjectMapper MAPPER = new ObjectMapper();

  // Strict key sets for structured redaction (avoid over-matching by substring).
  private static final Set<String> KEY_EMAIL = Set.of("email", "useremail", "adminemail");
  private static final Set<String> KEY_PHONE = Set.of("phone", "mobile", "receiverphone", "receiver_phone");
  private static final Set<String> KEY_ADDRESS = Set.of("address", "receiveraddress", "receiver_address");
  private static final Set<String> KEY_NAME = Set.of("name", "receivername", "receiver_name");
  private static final Set<String> KEY_PROVIDER_TRADE = Set.of("providertradeno", "provider_trade_no", "trackingno", "tracking_no", "tradeno", "trade_no");
  private static final Set<String> KEY_SECRET = Set.of(
      "password", "passwordhash", "password_hash",
      "secret", "jwtsecret", "jwt_secret",
      "token", "access_token", "refresh_token",
      "rawbody", "raw_body"
  );

  /** 对 audit diff_json 做“尽量不破坏结构”的脱敏 */
  public static String redactAuditDiffJson(String diffJson) {
    if (diffJson == null || diffJson.isBlank()) return diffJson;
    String s = diffJson.trim();

    // Prefer structured JSON redaction when possible.
    String structured = tryRedactJson(s);
    if (structured != null) {
      return structured;
    }

    // email
    s = EMAIL_RE.matcher(s).replaceAll(m -> maskEmail(m.group()));

    // phone
    Matcher pm = PHONE_RE.matcher(s);
    StringBuffer buf = new StringBuffer();
    while (pm.find()) {
      pm.appendReplacement(buf, Matcher.quoteReplacement(maskPhone(pm.group(1))));
    }
    pm.appendTail(buf);
    s = buf.toString();

    // address hints
    s = s.replaceAll("(?i)(receiverAddress\"\\s*:\\s*\")([^\"]+)(\")", "$1" + "******" + "$3");
    s = s.replaceAll("(?i)(address\"\\s*:\\s*\")([^\"]+)(\")", "$1" + "******" + "$3");
    return s;
  }

  private static String tryRedactJson(String raw) {
    String t = raw.trim();
    if (!(t.startsWith("{") || t.startsWith("["))) return null;
    try {
      JsonNode node = MAPPER.readTree(t);
      JsonNode redacted = redactJsonNode(node, null);
      return MAPPER.writeValueAsString(redacted);
    } catch (Exception ignored) {
      return null;
    }
  }

  private static JsonNode redactJsonNode(JsonNode node, String keyHint) throws JsonProcessingException {
    if (node == null || node.isNull()) return node;
    if (node.isObject()) {
      ObjectNode obj = (ObjectNode) node.deepCopy();
      obj.fieldNames().forEachRemaining(fn -> {
        JsonNode child = obj.get(fn);
        try {
          obj.set(fn, redactJsonNode(child, fn));
        } catch (Exception e) {
          // best effort: if something goes wrong, keep original
          obj.set(fn, child);
        }
      });
      return obj;
    }
    if (node.isArray()) {
      ArrayNode arr = (ArrayNode) node.deepCopy();
      for (int i = 0; i < arr.size(); i++) {
        JsonNode child = arr.get(i);
        arr.set(i, redactJsonNode(child, keyHint));
      }
      return arr;
    }
    if (node.isTextual()) {
      String v = node.asText();
      String k = normalizeKey(keyHint);
      if (KEY_SECRET.contains(k)) {
        return MAPPER.getNodeFactory().textNode("[REDACTED]");
      }
      if (KEY_EMAIL.contains(k)) {
        return MAPPER.getNodeFactory().textNode(maskEmail(v));
      }
      if (KEY_PHONE.contains(k)) {
        return MAPPER.getNodeFactory().textNode(maskPhone(v));
      }
      if (KEY_ADDRESS.contains(k)) {
        return MAPPER.getNodeFactory().textNode(maskAddress(v));
      }
      if (KEY_NAME.contains(k)) {
        return MAPPER.getNodeFactory().textNode(maskName(v));
      }
      if (KEY_PROVIDER_TRADE.contains(k)) {
        return MAPPER.getNodeFactory().textNode(maskProviderTradeNo(v));
      }

      // Fallback: apply same regex redaction to free text values.
      String s = v;
      s = EMAIL_RE.matcher(s).replaceAll(m -> maskEmail(m.group()));
      Matcher pm = PHONE_RE.matcher(s);
      StringBuffer buf = new StringBuffer();
      while (pm.find()) {
        pm.appendReplacement(buf, Matcher.quoteReplacement(maskPhone(pm.group(1))));
      }
      pm.appendTail(buf);
      s = buf.toString();
      return MAPPER.getNodeFactory().textNode(s);
    }
    return node;
  }

  private static String normalizeKey(String keyHint) {
    if (keyHint == null) return "";
    String k = keyHint.trim();
    if (k.isEmpty()) return "";
    // unify snake/camel: remove non-alnum and lowercase
    return k.replaceAll("[^A-Za-z0-9_]", "").toLowerCase();
  }
}
