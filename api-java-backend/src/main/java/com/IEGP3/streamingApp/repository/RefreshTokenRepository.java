package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.RefreshToken;
import com.IEGP3.streamingApp.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
  @org.springframework.data.jpa.repository.Query(
      "select t.user.id from RefreshToken t where t.tokenHash = :hash")
  Optional<Long> owner(String hash);

  Optional<RefreshToken> findByTokenHash(String tokenHash);

  List<RefreshToken> findByUserAndRevokedAtIsNull(User user);
}
