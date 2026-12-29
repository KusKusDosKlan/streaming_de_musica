package com.IEGP3.streamingApp.repository;

import com.IEGP3.streamingApp.model.User;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {
  boolean existsByIdAndSessionVersion(long id, int sessionVersion);

  Optional<User> findByEmail(String email);

  boolean existsByHandle(String handle);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.id = :id")
  Optional<User> lockById(long id);
}
