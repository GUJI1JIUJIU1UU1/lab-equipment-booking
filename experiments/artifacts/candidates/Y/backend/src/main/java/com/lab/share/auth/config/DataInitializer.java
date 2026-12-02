package com.lab.share.auth.config;

import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class DataInitializer {
  @Bean
  CommandLineRunner seedAdmin(
      UserRepository users,
      PasswordEncoder encoder,
      TransactionTemplate tx,
      @Value("${lab.admin.username}") String name,
      @Value("${lab.admin.password}") String password,
      @Value("${lab.admin.nick-name:系统管理员}") String nick) {
    return args -> {
      if (name.isBlank() && password.isBlank()) return;
      if (!name.matches("[A-Za-z0-9_]{3,30}")
          || password.length() < 8
          || password.length() > 64
          || password.getBytes(StandardCharsets.UTF_8).length > 72
          || password.isBlank()
          || nick.isBlank()
          || nick.length() > 30)
        throw new IllegalArgumentException(
            "Invalid ADMIN_USERNAME / ADMIN_PASSWORD / ADMIN_NICK_NAME");
      String normalized = name.toLowerCase(Locale.ROOT);
      tx.executeWithoutResult(
          status -> {
            var existing = users.findByUserName(normalized);
            if (existing.isPresent()) {
              if (!"admin".equals(existing.get().getRole()))
                throw new IllegalStateException(
                    "Bootstrap name already belongs to a regular user; choose another name");
              return; // Never silently reset an existing administrator's password.
            }
            User user = new User();
            user.setUserName(normalized);
            user.setPassword(encoder.encode(password));
            user.setNickName(nick);
            user.setRole("admin");
            user.setStatus("0");
            users.saveAndFlush(user);
          });
    };
  }
}
