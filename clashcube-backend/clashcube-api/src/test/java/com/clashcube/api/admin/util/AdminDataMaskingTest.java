package com.clashcube.api.admin.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class AdminDataMaskingTest {

  @Test
  void redactAuditDiffJson_structuredJson_redactsByKey() {
    String in = """
        {"email":"alice@example.com","receiverPhone":"13812341234","receiverAddress":"上海市浦东新区世纪大道100号","providerTradeNo":"20260101000000000001","note":"ok"}
        """.trim();
    String out = AdminDataMasking.redactAuditDiffJson(in);
    assertTrue(out.startsWith("{") && out.endsWith("}"));
    assertTrue(out.contains("a***@e***.com"), out);
    assertTrue(out.contains("138****1234"), out);
    assertTrue(out.contains("上海市浦东"), out);
    assertTrue(out.contains("…"), out);
    assertTrue(out.contains("2026****0001"), out);
    assertTrue(out.contains("\"note\":\"ok\""), out);
  }

  @Test
  void redactAuditDiffJson_plainText_redactsEmailAndPhone() {
    String in = "changed email=alice@example.com phone=13812341234";
    String out = AdminDataMasking.redactAuditDiffJson(in);
    assertTrue(out.contains("a***@e***.com"), out);
    assertTrue(out.contains("138****1234"), out);
  }

  @Test
  void redactAuditDiffJson_longToken_redacts() {
    String in = "{\"token\":\"ABCD1234EFGH5678IJKL\"}";
    String out = AdminDataMasking.redactAuditDiffJson(in);
    assertTrue(out.contains("[REDACTED]") || out.contains("ABCD****IJKL"), out);
  }

  @Test
  void redactAuditDiffJson_nestedJson_arrays_redactsDeepFields() {
    String in = """
        {
          "before": {"receiver_phone":"13812341234","receiver_address":"北京市朝阳区望京街道1号"},
          "after": {"receiverPhone":"13812341234","receiverAddress":"北京市朝阳区望京街道1号"},
          "events": [
            {"raw_body":"{\\"email\\":\\"alice@example.com\\",\\"phone\\":\\"13812341234\\"}"},
            {"note":"keep-this"}
          ]
        }
        """.trim();
    String out = AdminDataMasking.redactAuditDiffJson(in);
    assertTrue(out.contains("138****1234"), out);
    assertTrue(out.contains("北京市朝阳"), out);
    assertTrue(out.contains("…"), out);
    assertTrue(out.contains("[REDACTED]"), out); // raw_body
    assertTrue(out.contains("keep-this"), out);
  }
}

