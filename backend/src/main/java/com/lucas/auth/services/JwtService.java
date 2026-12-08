package com.lucas.auth.services;

import com.lucas.auth.entities.Role;
import com.lucas.auth.entities.User;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.stream.Collectors;

@Service
public class JwtService {

  static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(5);
  private static final Duration REFRESH_TOKEN_TTL = Duration.ofHours(24);
  private static final String ISSUER = "auth-service-api";
  // Tells the two token kinds apart: both are signed with the same key.
  private static final String TOKEN_USE_CLAIM = "token_use";
  private static final String ACCESS_TOKEN_USE = "access";
  private static final String REFRESH_TOKEN_USE = "refresh";

  private final JwtEncoder jwtEncoder;

  public JwtService(JwtEncoder jwtEncoder) {
    this.jwtEncoder = jwtEncoder;
  }

  public String generateAccessToken(User user) {
    String scope = user.getRoles().stream()
        .map(Role::getName)
        .collect(Collectors.joining(" "));

    return encode(claimsFor(user, ACCESS_TOKEN_TTL, ACCESS_TOKEN_USE).claim("scope", scope));
  }

  public String generateRefreshToken(User user) {
    return encode(claimsFor(user, REFRESH_TOKEN_TTL, REFRESH_TOKEN_USE));
  }

  public boolean isRefreshToken(Jwt jwt) {
    return REFRESH_TOKEN_USE.equals(jwt.getClaimAsString(TOKEN_USE_CLAIM));
  }

  private JwtClaimsSet.Builder claimsFor(User user, Duration timeToLive, String tokenUse) {
    Instant now = Instant.now();
    return JwtClaimsSet.builder()
        .issuer(ISSUER)
        .subject(user.getId().toString())
        .issuedAt(now)
        .expiresAt(now.plus(timeToLive))
        .claim(TOKEN_USE_CLAIM, tokenUse);
  }

  private String encode(JwtClaimsSet.Builder claims) {
    return jwtEncoder.encode(JwtEncoderParameters.from(claims.build())).getTokenValue();
  }
}
