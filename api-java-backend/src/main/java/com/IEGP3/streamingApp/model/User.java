package com.IEGP3.streamingApp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String name;
  private String email;
  private String handle;
  @com.fasterxml.jackson.annotation.JsonIgnore private String passwordHash;

  @ManyToOne(optional = false)
  private Role role;

  private LocalDateTime emailVerifiedAt;
  private int sessionVersion;
  private String bio;

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(String value) {
    name = value;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String value) {
    email = value;
  }

  public String getHandle() {
    return handle;
  }

  public void setHandle(String value) {
    handle = value;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(String value) {
    passwordHash = value;
  }

  public Role getRole() {
    return role;
  }

  public void setRole(Role value) {
    role = value;
  }

  public LocalDateTime getEmailVerifiedAt() {
    return emailVerifiedAt;
  }

  public void setEmailVerifiedAt(LocalDateTime value) {
    emailVerifiedAt = value;
  }

  public int getSessionVersion() {
    return sessionVersion;
  }

  public void setSessionVersion(int value) {
    sessionVersion = value;
  }

  public String getBio() {
    return bio;
  }

  public void setBio(String value) {
    bio = value;
  }
}
