package com.hotel.booking.security;

import com.hotel.booking.config.JwtProperties;
import com.hotel.booking.common.exception.InvalidTokenException;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Sinh va parse JWT (JJWT 0.12.x API).
 * Token chua: sub = email, claim "uid" = userId, claim "role" = ten role,
 * claim "type" = ACCESS/REFRESH (de phan biet, tranh dung nham refresh token
 * nhu access token).
 */
@Component
public class JwtTokenProvider {
    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);
    private static final String CLAIM_USER_ID = "uid";
    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TYPE = "type";

    private final JwtProperties jwtProperties;
    private final SecretKey signingKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        if (jwtProperties.getSecret() == null || jwtProperties.getSecret().startsWith("change-this-secret")) {
            log.warn("CANH BAO BAO MAT: Dang dung JWT_SECRET mac dinh! Hay cau hinh bien moi truong JWT_SECRET truoc khi deploy production.");
        }
        this.signingKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(Long userId, String email, String role){
        return buildToken(userId, email, role, "ACCESS", jwtProperties.getAccessTokenExpMinutes(), ChronoUnit.MINUTES);
    }

    public String generateRefreshToken(Long userId, String email, String role){
        return buildToken(userId, email, role, "REFRESH", jwtProperties.getRefreshTokenExpDays(), ChronoUnit.DAYS);
    }

    public String buildToken(Long userId, String email, String role, String type, long amount, ChronoUnit unit){
        Instant now = Instant.now();
        Instant expiry = now.plus(amount, unit);
        return Jwts.builder()
                .subject(email)
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_ROLE, role)
                .claim(CLAIM_TYPE, type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }
    public JwtPrincipal parseAndValidate(String token, String exceptedType){
        try {
            var claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (claims.getExpiration() == null) {
                throw new InvalidTokenException("Token thieu thoi han");
            }
            String type = claims.get(CLAIM_TYPE, String.class);
            if (!exceptedType.equals(type)) {
                throw new InvalidTokenException("Loai token khong hop le, can " + exceptedType);
            }
            return new JwtPrincipal(
                    claims.get(CLAIM_USER_ID, Long.class),
                    claims.getSubject(),
                    claims.get(CLAIM_ROLE, String.class)
            );
        } catch (ExpiredJwtException e) {
            throw new InvalidTokenException("Token da het han");
        } catch (JwtException | IllegalArgumentException e){
            throw new InvalidTokenException("Token khong hop le");
        }
    }

    public record JwtPrincipal(Long userId, String email, String role){

    }
}
