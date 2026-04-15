package com.clashcube.api.security;

import java.security.Principal;
import org.springframework.security.core.AuthenticatedPrincipal;

public record UserPrincipal(long userId, String email) implements Principal, AuthenticatedPrincipal {
  @Override
  public String getName() {
    return email;
  }
}

