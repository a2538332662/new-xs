package com.clashcube.api.admin.security;

import java.util.List;

public record AdminPrincipal(long adminUserId, String email, List<String> roleCodes, List<String> permissions) {
  public boolean hasRole(String roleCode) {
    if (roleCode == null) return false;
    return roleCodes != null && roleCodes.stream().anyMatch(r -> roleCode.equalsIgnoreCase(r));
  }

  public boolean hasPermission(String permission) {
    if (permission == null) return false;
    return permissions != null && permissions.stream().anyMatch(p -> permission.equalsIgnoreCase(p));
  }
}

