package com.lab.share.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "auth_session")
public class AuthSession {
  @Id
  @Column(length = 64)
  private String tokenHash;

  @Column(nullable = false)
  private Long userId;

  @Column(nullable = false)
  private Instant expiresAt;

  protected AuthSession() {}

  public AuthSession(String tokenHash, Long userId, Instant expiresAt) {
    this.tokenHash = tokenHash;
    this.userId = userId;
    this.expiresAt = expiresAt;
  }

  public Long getUserId() {
    return userId;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }
}
