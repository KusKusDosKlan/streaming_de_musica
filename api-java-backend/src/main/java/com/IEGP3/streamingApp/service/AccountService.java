package com.IEGP3.streamingApp.service;

import static com.IEGP3.streamingApp.model.VerificationToken.Purpose.*;

import com.IEGP3.streamingApp.dto.*;
import com.IEGP3.streamingApp.model.*;
import com.IEGP3.streamingApp.repository.*;
import com.IEGP3.streamingApp.security.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class AccountService {
  private final UserRepository users;
  private final RoleRepository roles;
  private final RefreshTokenRepository refreshes;
  private final VerificationTokenRepository tokens;
  private final PasswordEncoder passwords;
  private final EmailService mail;
  private final AccessTokens jwt;
  private final Attempts attempts;
  private final String dummy;
  private final SecureRandom random = new SecureRandom();

  public AccountService(
      UserRepository users,
      RoleRepository roles,
      RefreshTokenRepository refreshes,
      VerificationTokenRepository tokens,
      PasswordEncoder passwords,
      EmailService mail,
      AccessTokens jwt,
      Attempts attempts) {
    this.users = users;
    this.roles = roles;
    this.refreshes = refreshes;
    this.tokens = tokens;
    this.passwords = passwords;
    this.mail = mail;
    this.jwt = jwt;
    this.attempts = attempts;
    dummy = passwords.encode(randomToken());
  }

  private LocalDateTime now() {
    return LocalDateTime.now(ZoneOffset.UTC);
  }

  private String randomToken() {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String digest(String raw) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private String encode(String password) {
    int length = password.codePointCount(0, password.length());
    if (length < 8 || length > 64 || password.getBytes(StandardCharsets.UTF_8).length > 72)
      throw Problem.validation("A senha deve ter de 8 a 64 caracteres e até 72 bytes.");
    return passwords.encode(password);
  }

  private Problem duplicate() {
    return new Problem(409, "EMAIL_ALREADY_EXISTS", "Esse e-mail já tem uma conta.");
  }

  public Account.View register(Account.Register input) {
    if (users.findByEmail(input.email()).isPresent()) throw duplicate();
    if (input.handle() != null && users.existsByHandle(input.handle()))
      throw new Problem(409, "HANDLE_TAKEN", "Esse nome de usuário já está em uso.");
    User user = new User();
    user.setEmail(input.email());
    user.setName(input.name());
    user.setHandle(input.handle());
    user.setPasswordHash(encode(input.password()));
    user.setRole(roles.findByName("USER"));
    try {
      users.saveAndFlush(user);
    } catch (DataIntegrityViolationException ex) {
      throw duplicate();
    }
    send(user, false);
    return Account.View.of(user);
  }

  private void send(User user, boolean reset) {
    String raw = randomToken();
    var token = new VerificationToken();
    token.setUser(user);
    token.setToken(digest(raw));
    token.setType(reset ? PASSWORD_RESET : EMAIL_VERIFICATION);
    token.setExpiresAt(reset ? now().plusMinutes(30) : now().plusHours(24));
    tokens.saveAndFlush(token);
    mail.send(user.getEmail(), raw, reset);
  }

  public void forgot(String email) {
    try {
      users
          .findByEmail(email)
          .ifPresent(
              account -> {
                var user = users.lockById(account.getId()).orElseThrow();
                tokens
                    .findByUserAndTypeAndUsedAtIsNull(user, PASSWORD_RESET)
                    .forEach(t -> t.setUsedAt(now()));
                send(user, true);
              });
    } catch (Problem failure) {
      if (failure.status != 503) throw failure;
      // O resultado público não revela se a conta existe durante falhas de SMTP.
      org.springframework.transaction.interceptor.TransactionAspectSupport
          .currentTransactionStatus()
          .setRollbackOnly();
      org.slf4j.LoggerFactory.getLogger(AccountService.class)
          .warn("Recuperação indisponível. Confira o SMTP.");
    }
  }

  private Problem invalid() {
    return new Problem(400, "ACCOUNT_TOKEN_INVALID", "Link inválido, expirado ou já utilizado.");
  }

  // Todas as operações de token bloqueiam primeiro a conta e depois consomem o token.
  private User consume(String raw, VerificationToken.Purpose purpose) {
    Long id = tokens.owner(digest(raw), purpose).orElseThrow(this::invalid);
    User user = users.lockById(id).orElseThrow(this::invalid);
    var token = tokens.findByTokenAndType(digest(raw), purpose).orElseThrow(this::invalid);
    if (token.getUsedAt() != null || !token.getExpiresAt().isAfter(now())) throw invalid();
    token.setUsedAt(now());
    return user;
  }

  public void verify(String token) {
    consume(token, EMAIL_VERIFICATION).setEmailVerifiedAt(now());
  }

  public void reset(String token, String password) {
    User user = consume(token, PASSWORD_RESET);
    user.setPasswordHash(encode(password));
    user.setSessionVersion(user.getSessionVersion() + 1);
    refreshes.findByUserAndRevokedAtIsNull(user).forEach(t -> t.setRevokedAt(now()));
  }

  public User authenticate(String email, String password, String ip) {
    email = Account.normalize(email);
    if (email == null || email.isEmpty() || email.length() > 160 || password == null)
      throw Problem.validation("Informe e-mail e senha.");
    attempts.check(email, ip);
    var user = users.findByEmail(email).orElse(null);
    if (password.getBytes(StandardCharsets.UTF_8).length > 72
        || !passwords.matches(password, user == null ? dummy : user.getPasswordHash())
        || user == null) {
      attempts.fail(email, ip);
      throw new Problem(401, "INVALID_CREDENTIALS", "E-mail ou senha inválidos.");
    }
    if (user.getEmailVerifiedAt() == null)
      throw new Problem(403, "EMAIL_NOT_VERIFIED", "Confirme seu e-mail para entrar.");
    if (!Set.of("USER", "ADMIN").contains(user.getRole().getName()))
      throw new Problem(403, "FORBIDDEN", "Conta sem permissão.");
    attempts.success(email);
    return user;
  }

  private AuthResponseDTO issue(User user) {
    String raw = randomToken();
    var refresh = new RefreshToken();
    refresh.setUser(user);
    refresh.setTokenHash(digest(raw));
    refresh.setExpiresAt(now().plusHours(24));
    refreshes.save(refresh);
    return new AuthResponseDTO(jwt.issue(user), raw, 600, "Bearer", Account.View.of(user));
  }

  public AuthResponseDTO login(LoginRequestDTO request, String ip) {
    return issue(authenticate(request.email(), request.password(), ip));
  }

  private Problem denied() {
    return new Problem(401, "INVALID_REFRESH_TOKEN", "Acesso expirado. Entre novamente.");
  }

  private User revoke(String raw) {
    String hash = digest(raw);
    long id = refreshes.owner(hash).orElseThrow(this::denied);
    var user = users.lockById(id).orElseThrow(this::denied);
    var token = refreshes.findByTokenHash(hash).orElseThrow(this::denied);
    if (token.getRevokedAt() != null || !token.getExpiresAt().isAfter(now())) throw denied();
    token.setRevokedAt(now());
    return user;
  }

  public AuthResponseDTO renew(String raw) {
    return issue(revoke(raw));
  }

  public void logout(String raw) {
    revoke(raw);
  }
}
