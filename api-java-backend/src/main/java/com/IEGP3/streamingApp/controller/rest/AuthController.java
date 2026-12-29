package com.IEGP3.streamingApp.controller.rest;

import static org.springframework.http.HttpStatus.*;

import com.IEGP3.streamingApp.dto.*;
import com.IEGP3.streamingApp.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  private final AccountService service;

  public AuthController(AccountService service) {
    this.service = service;
  }

  @PostMapping("/register")
  @ResponseStatus(CREATED)
  public Account.View register(@Valid @RequestBody Account.Register input) {
    return service.register(input);
  }

  @PostMapping("/verify-email")
  @ResponseStatus(NO_CONTENT)
  public void verify(@Valid @RequestBody Account.Confirm input) {
    service.verify(input.token());
  }

  @PostMapping("/login")
  public AuthResponseDTO login(
      @Valid @RequestBody LoginRequestDTO input, HttpServletRequest request) {
    return service.login(input, request.getRemoteAddr());
  }

  @PostMapping("/refresh")
  public AuthResponseDTO renew(@Valid @RequestBody Account.Refresh input) {
    return service.renew(input.refreshToken());
  }

  @PostMapping("/logout")
  @ResponseStatus(NO_CONTENT)
  public void logout(@Valid @RequestBody Account.Refresh input) {
    service.logout(input.refreshToken());
  }

  @PostMapping("/forgot-password")
  public Map<String, String> forgot(@Valid @RequestBody Account.Forgot input) {
    service.forgot(input.email());
    return Map.of("message", "Se houver uma conta para este e-mail, enviaremos as instruções.");
  }

  @PostMapping("/reset-password")
  @ResponseStatus(NO_CONTENT)
  public void reset(@Valid @RequestBody Account.Reset input) {
    service.reset(input.token(), input.newPassword());
  }
}
