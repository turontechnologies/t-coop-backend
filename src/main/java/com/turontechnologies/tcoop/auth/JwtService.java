package com.turontechnologies.tcoop.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.turontechnologies.tcoop.member.Member;

/**
 * Issues and validates the JWTs that every authenticated request carries in
 * its Authorization header. The token's subject is the member's ID; a
 * custom "role" claim carries super_admin/admin/member so authorization
 * checks don't need a database round-trip on every request.
 */
@Service
public class JwtService {

  private final SecretKey signingKey;
  private final long expirationMinutes;

  public JwtService(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes) {
    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expirationMinutes = expirationMinutes;
  }

  /** Who a session belongs to, and the phone it was opened on (null on the web). */
  public record Session(String memberId, String deviceId) {}

  public String generateToken(Member member) {
    return generateToken(member, null);
  }

  public String generateToken(Member member, String deviceId) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(member.getId())
        .claim("role", member.getRole())
        .claim("device", deviceId)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(expirationMinutes * 60)))
        .signWith(signingKey)
        .compact();
  }

  /** A short-lived pass for one purpose only. It never works as a session. */
  public String generatePass(String subject, String purpose, int minutes) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(subject)
        .claim("purpose", purpose)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(minutes * 60L)))
        .signWith(signingKey)
        .compact();
  }

  /** The pass's subject, when it's valid and was made for this purpose. */
  public Optional<String> parsePass(String token, String purpose) {
    return parse(token)
        .filter(claims -> purpose.equals(claims.get("purpose", String.class)))
        .map(Claims::getSubject);
  }

  /** The session, if the token is a valid and unexpired one, empty otherwise. */
  public Optional<Session> parseSession(String token) {
    return parse(token)
        .filter(claims -> claims.get("purpose") == null)
        .map(claims -> new Session(claims.getSubject(), claims.get("device", String.class)));
  }

  private Optional<Claims> parse(String token) {
    if (token == null) return Optional.empty();
    try {
      return Optional.of(
          Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload());
    } catch (JwtException | IllegalArgumentException e) {
      return Optional.empty();
    }
  }
}
