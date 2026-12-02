package com.lab.share.auth.security;

/** Shared identity for B/C/D. Never obtain ownership from a request userId. */
public record CurrentUser(Long userId, String userName, String role, String token) {
  public boolean isAdmin() {
    return "admin".equals(role);
  }
}
