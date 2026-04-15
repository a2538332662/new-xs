package com.clashcube.api.admin.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AdminJwtAuthFilter extends OncePerRequestFilter {
  private final AdminJwtService adminJwtService;
  private final ObjectProvider<JdbcTemplate> jdbcTemplateProvider;

  public AdminJwtAuthFilter(AdminJwtService adminJwtService, ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
    this.adminJwtService = adminJwtService;
    this.jdbcTemplateProvider = jdbcTemplateProvider;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain
  ) throws ServletException, IOException {
    String path = request.getRequestURI();
    if (path == null || !path.startsWith("/admin/api/")) {
      filterChain.doFilter(request, response);
      return;
    }

    String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (auth != null && auth.startsWith("Bearer ")) {
      String token = auth.substring("Bearer ".length()).trim();
      try {
        AdminJwtUser user = adminJwtService.parse(token);
        JdbcTemplate jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
        if (jdbcTemplate == null) {
          SecurityContextHolder.clearContext();
          filterChain.doFilter(request, response);
          return;
        }
        String status = jdbcTemplate.queryForObject(
            "SELECT status FROM admin_users WHERE id = ?",
            String.class,
            user.adminUserId()
        );
        if (!"ACTIVE".equals(status)) {
          SecurityContextHolder.clearContext();
          filterChain.doFilter(request, response);
          return;
        }

        List<String> roleCodes = jdbcTemplate.query(
            "SELECT r.code FROM admin_user_roles ur "
                + "JOIN admin_roles r ON r.id = ur.role_id "
                + "WHERE ur.admin_user_id = ?",
            (rs, n) -> rs.getString("code"),
            user.adminUserId()
        );
        Set<String> permissions = AdminPermissionMatrix.resolvePermissions(roleCodes);
        var principal = new AdminPrincipal(user.adminUserId(), user.email(), roleCodes, List.copyOf(permissions));
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        for (String code : roleCodes) {
          authorities.add(new SimpleGrantedAuthority("ROLE_" + code));
        }
        for (String permission : permissions) {
          authorities.add(new SimpleGrantedAuthority("PERM_" + permission));
        }
        var authentication = new UsernamePasswordAuthenticationToken(
            principal,
            null,
            authorities
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
      } catch (Exception ignored) {
        SecurityContextHolder.clearContext();
      }
    }
    filterChain.doFilter(request, response);
  }
}

