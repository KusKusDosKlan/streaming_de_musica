package com.IEGP3.streamingApp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "verification_tokens")
public class VerificationToken {
  public enum Purpose {
    EMAIL_VERIFICATION,
    PASSWORD_RESET
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(optional = false)
  private User user;

  @com.fasterxml.jackson.annotation.JsonIgnore private String token;

  @Enumerated(EnumType.STRING)
  private Purpose type;

  @com.fasterxml.jackson.annotation.JsonIgnore private String codeHash;
  private int failures;

  public void setCodeHash(String value) {
    codeHash = value;
  }

  public String getCodeHash() {
    return codeHash;
  }

  public int getFailures() {
    return failures;
  }

  public void fail() {
    failures++;
  }

  private LocalDateTime expiresAt;
  private LocalDateTime usedAt;

  public Long getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public void setUser(User value) {
    user = value;
  }

  public String getToken() {
    return token;
  }

  public void setToken(String value) {
    token = value;
  }

  public Purpose getType() {
    return type;
  }

  public void setType(Purpose value) {
    type = value;
  }

  public LocalDateTime getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(LocalDateTime value) {
    expiresAt = value;
  }

  public LocalDateTime getUsedAt() {
    return usedAt;
  }

  public void setUsedAt(LocalDateTime value) {
    usedAt = value;
  }
}
