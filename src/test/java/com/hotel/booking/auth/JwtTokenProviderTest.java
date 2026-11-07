package com.hotel.booking.auth;

import com.hotel.booking.security.JwtTokenProvider;
import com.hotel.booking.config.JwtProperties;
import com.hotel.booking.common.exception.InvalidTokenException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import static org.assertj.core.api.Assertions.*;

class JwtTokenProviderTest {
    private static final String SECRET = "test-only-signing-key-at-least-32-characters-long";
    private JwtTokenProvider provider() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        return new JwtTokenProvider(properties);
    }

    @Test
    void accessTokenExpiresAfterThirtyMinutes() {
        String token = provider().generateAccessToken(1L, "guest@test.local", "ROLE_GUEST");
        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes()))
                .build().parseSignedClaims(token).getPayload();
        assertThat(Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()))
                .isEqualTo(Duration.ofMinutes(30));
        assertThat(claims.getIssuedAt().toInstant()).isBeforeOrEqualTo(Instant.now());
        assertThat(provider().parseAndValidate(token, "ACCESS").userId()).isEqualTo(1L);
    }

    @Test
    void refreshTokenExpiresAfterSevenDaysAndCannotBeUsedAsAccess() {
        String token = provider().generateRefreshToken(1L, "guest@test.local", "ROLE_GUEST");
        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes()))
                .build().parseSignedClaims(token).getPayload();
        assertThat(Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()))
                .isEqualTo(Duration.ofDays(7));
        assertThat(provider().parseAndValidate(token, "REFRESH").userId()).isEqualTo(1L);
        assertThatThrownBy(() -> provider().parseAndValidate(token, "ACCESS"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = provider().buildToken(1L, "guest@test.local", "ROLE_GUEST", "ACCESS", -1, ChronoUnit.MINUTES);
        assertThatThrownBy(() -> provider().parseAndValidate(token, "ACCESS"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void legacyTokenWithoutExpirationIsRejected() {
        String token = Jwts.builder().subject("guest@test.local").claim("type", "ACCESS")
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes())).compact();
        assertThatThrownBy(() -> provider().parseAndValidate(token, "ACCESS"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void wrongSignatureIsRejected() {
        String token = Jwts.builder().subject("guest@test.local").claim("type", "ACCESS")
                .signWith(Keys.hmacShaKeyFor((SECRET + "different").getBytes())).compact();
        assertThatThrownBy(() -> provider().parseAndValidate(token, "ACCESS"))
                .isInstanceOf(InvalidTokenException.class);
    }
}
