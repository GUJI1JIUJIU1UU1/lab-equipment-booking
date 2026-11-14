package com.lab.share.auth.security;

import com.lab.share.auth.entity.AuthSession;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.repository.SessionRepository;
import com.lab.share.auth.repository.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.*;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenService {
  private static final String ISSUER = "lab-share";
  private final UserRepository users;
  private final SessionRepository sessions;
  private final JwtEncoder encoder;
  private final JwtDecoder decoder;
  private final Duration ttl;
  private final Clock clock;

  public TokenService(
      UserRepository users,
      SessionRepository sessions,
      Clock clock,
      @Value("${lab.jwt-secret}") String secret,
      @Value("${lab.token-ttl:PT2H}") Duration ttl) {
    byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
    if (bytes.length < 32)
      throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes");
    if (ttl.isNegative() || ttl.isZero() || ttl.compareTo(Duration.ofDays(7)) > 0)
      throw new IllegalArgumentException("TOKEN_TTL must be positive and at most 7 days");
    var key = new SecretKeySpec(bytes, "HmacSHA256");
    this.users = users;
    this.sessions = sessions;
    this.clock = clock;
    this.ttl = ttl;
    this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    var jwtDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
    this.decoder = jwtDecoder;
  }

  @Transactional
  public String issue(User user) {
    Instant now = clock.instant();
    Instant expires = now.plus(ttl);
    var claims =
        JwtClaimsSet.builder()
            .issuer(ISSUER)
            .subject(user.getUserId().toString())
            .issuedAt(now)
            .expiresAt(expires)
            .id(UUID.randomUUID().toString())
            .build();
    var header = JwsHeader.with(MacAlgorithm.HS256).build();
    String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    sessions.save(new AuthSession(digest(token), user.getUserId(), expires));
    return token;
  }

  @Transactional(readOnly = true)
  public CurrentUser authenticate(String token) {
    try {
      var jwt = decoder.decode(token);
      var session = sessions.findById(digest(token)).orElseThrow(TokenService::invalid);
      if (!session.getExpiresAt().isAfter(clock.instant())
          || !session.getUserId().toString().equals(jwt.getSubject())) throw invalid();
      User user = users.findById(session.getUserId()).orElseThrow(TokenService::invalid);
      if (!"0".equals(user.getStatus())) throw new ApiException(401, "账号已停用");
      return new CurrentUser(user.getUserId(), user.getUserName(), user.getRole(), token);
    } catch (JwtException | IllegalArgumentException ex) {
      throw invalid();
    }
  }

  @Transactional
  public void revoke(String token) {
    sessions.deleteById(digest(token));
  }

  @Transactional
  @Scheduled(fixedDelay = 3600000)
  public void purgeExpired() {
    sessions.deleteExpired(clock.instant());
  }

  private static ApiException invalid() {
    return new ApiException(401, "未登录或令牌已失效");
  }

  private static String digest(String token) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
