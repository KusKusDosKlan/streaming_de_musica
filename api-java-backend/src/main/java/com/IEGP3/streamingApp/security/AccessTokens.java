package com.IEGP3.streamingApp.security;

import com.IEGP3.streamingApp.model.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.*;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
public class AccessTokens {
  private static final String ISSUER = "streaming-app";
  private static final String AUDIENCE = "streaming-api";
  private final SecretKeySpec key;
  private final JwtEncoder encoder;

  public AccessTokens(@Value("${app.jwt-secret}") String secret, Environment env) {
    byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
    if (secret.isBlank() && !env.matchesProfiles("prod")) {
      bytes = new byte[32];
      new SecureRandom().nextBytes(bytes);
    }
    if (bytes.length < 32 || secret.isBlank() && env.matchesProfiles("prod"))
      throw new IllegalStateException("Configure JWT_SECRET com pelo menos 32 bytes aleatórios.");
    key = new SecretKeySpec(bytes, "HmacSHA256");
    encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
  }

  public String issue(User user) {
    Instant now = Instant.now();
    var claims =
        JwtClaimsSet.builder()
            .issuer(ISSUER)
            .audience(List.of(AUDIENCE))
            .subject(user.getId().toString())
            .claim("role", user.getRole().getName())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(600))
            .build();
    var header = JwsHeader.with(MacAlgorithm.HS256).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }

  @Bean
  JwtDecoder jwtDecoder() {
    var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    OAuth2TokenValidator<Jwt> claims =
        jwt ->
            jwt.getExpiresAt() != null
                    && jwt.getAudience() != null
                    && jwt.getAudience().contains(AUDIENCE)
                    && jwt.getSubject() != null
                    && jwt.getSubject().matches("[1-9][0-9]*")
                    && ("ADMIN".equals(jwt.getClaimAsString("role"))
                        || "USER".equals(jwt.getClaimAsString("role")))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(ISSUER), claims));
    return decoder;
  }
}
