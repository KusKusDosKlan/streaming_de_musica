package com.IEGP3.streamingApp.dto;

import jakarta.validation.constraints.*;

public record LoginRequestDTO(
    @NotBlank @Email @Size(max = 160) String email,
    @NotNull @Size(min = 1, max = 128) String password) {
  public LoginRequestDTO {
    email = Account.normalize(email);
  }
}
