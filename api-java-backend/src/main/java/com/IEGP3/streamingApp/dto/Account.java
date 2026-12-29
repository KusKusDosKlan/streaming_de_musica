package com.IEGP3.streamingApp.dto;

import com.IEGP3.streamingApp.model.User;
import jakarta.validation.constraints.*;
import java.util.Locale;

public final class Account {
  private Account() {}

  public static String normalize(String value) {
    return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
  }

  public record Register(
      @NotBlank @Size(min = 2, max = 120) String name,
      @NotBlank @Email @Size(max = 160) String email,
      @NotNull String password,
      @Pattern(regexp = "[a-z][a-z0-9_.]{2,29}") String handle) {
    public Register {
      name = name == null ? null : name.strip();
      email = normalize(email);
      handle = normalize(handle);
    }
  }

  public record View(long id, String name, String email, String role, boolean emailVerified) {
    public static View of(User u) {
      return new View(
          u.getId(),
          u.getName(),
          u.getEmail(),
          u.getRole().getName(),
          u.getEmailVerifiedAt() != null);
    }
  }

  public record Confirm(@NotBlank @Size(max = 128) String token) {}

  public record Refresh(@NotBlank @Size(max = 128) String refreshToken) {}

  public record Forgot(@NotBlank @Email @Size(max = 160) String email) {
    public Forgot {
      email = normalize(email);
    }
  }

  public record Reset(@NotBlank @Size(max = 128) String token, @NotNull String newPassword) {}
}
