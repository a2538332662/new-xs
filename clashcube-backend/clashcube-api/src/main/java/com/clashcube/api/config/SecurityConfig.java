package com.clashcube.api.config;

import com.clashcube.api.admin.security.AdminJwtAuthFilter;
import com.clashcube.api.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
public class SecurityConfig {
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter, AdminJwtAuthFilter adminJwtAuthFilter) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            // Admin auth
            .requestMatchers(
                "/admin/api/auth/login",
                "/admin/api/auth/bootstrap",
                "/admin/api/auth/me"
            ).permitAll()
            .requestMatchers("/admin/api/**").hasAuthority("ROLE_ADMIN")

            .requestMatchers(
                "/api/health",
                "/api/db/ping",
                "/api/skus",
                "/api/auth/register",
                "/api/auth/login",
                "/api/fulfillment/ship",
                "/swagger-ui/**",
                "/api-docs/**"
            ).permitAll()
            .requestMatchers("/api/**").hasAuthority("ROLE_USER")
            .anyRequest().permitAll()
        )
        .addFilterBefore(adminJwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  @Bean
  public UserDetailsService userDetailsService() {
    return new InMemoryUserDetailsManager();
  }
}

