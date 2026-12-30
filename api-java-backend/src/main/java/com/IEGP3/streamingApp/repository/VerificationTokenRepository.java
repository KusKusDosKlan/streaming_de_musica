package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.User;
import com.IEGP3.streamingApp.model.VerificationToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {
  @org.springframework.data.jpa.repository.Query(
      "select t.user.id from VerificationToken t where t.token = :hash and t.type = :type")
  Optional<Long> owner(String hash, VerificationToken.Purpose type);

  Optional<VerificationToken> findByTokenAndType(String token, VerificationToken.Purpose type);

  List<VerificationToken> findByUserAndTypeAndUsedAtIsNull(
      User user, VerificationToken.Purpose type);
}
