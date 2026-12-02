package com.lab.share.auth.repository;

import com.lab.share.auth.entity.AuthSession;
import java.time.Instant;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface SessionRepository extends JpaRepository<AuthSession, String> {
  @Modifying
  @Query("delete from AuthSession s where s.userId = :userId")
  void revokeUser(@Param("userId") Long userId);

  @Modifying
  @Query("delete from AuthSession s where s.expiresAt <= :now")
  void deleteExpired(@Param("now") Instant now);
}
