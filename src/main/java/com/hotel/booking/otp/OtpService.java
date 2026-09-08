package com.hotel.booking.otp;

import com.hotel.booking.common.exception.InvalidOtpException;
import com.hotel.booking.common.exception.OtpExpiredException;
import com.hotel.booking.common.exception.OtpMaxAttemptsExceededException;
import com.hotel.booking.common.exception.OtpResendCooldownException;
import com.hotel.booking.config.OtpProperties;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Quan ly OTP hoan toan trong Redis (khong tao entity DB) vi vong doi rat
 * ngan - xem muc 14.2 tai lieu thiet ke.
 *
 * Key chinh:  otp:{purpose}:{email}      value = "{code}:{attemptCount}"  TTL = ttlSeconds
 * Key cooldown: otp:cooldown:{purpose}:{email}  value = "1"               TTL = resendCooldownSeconds
 */
@Service
public class OtpService {

    private static final String OTP_KEY_PREFIX = "otp:";
    private static final String COOLDOWN_KEY_PREFIX = "otp:cooldown:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final OtpProperties otpProperties;

    public OtpService(StringRedisTemplate redisTemplate, OtpProperties otpProperties) {
        this.redisTemplate = redisTemplate;
        this.otpProperties = otpProperties;
    }

    /**
     * Sinh OTP moi va luu vao Redis. KHONG tu gui email o day - tach rieng
     * de OtpService chi lo phan luu tru/kiem tra, con AuthService dieu phoi
     * goi EmailService (giu single responsibility, de test).
     *
     * @return ma OTP 6 so vua sinh, de caller truyen cho EmailService gui di
     */
    public String generate(String purpose, String email) {
        String cooldownKey = cooldownKey(purpose, email);
        Boolean stillCoolingDown = redisTemplate.hasKey(cooldownKey);
        if (Boolean.TRUE.equals(stillCoolingDown)) {
            Long ttl = redisTemplate.getExpire(cooldownKey);
            throw new OtpResendCooldownException(ttl == null ? otpProperties.getResendCooldownSeconds() : ttl);
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String otpKey = otpKey(purpose, email);

        redisTemplate.opsForValue().set(otpKey, code + ":0", Duration.ofSeconds(otpProperties.getTtlSeconds()));
        redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofSeconds(otpProperties.getResendCooldownSeconds()));

        return code;
    }

    /**
     * Xac thuc OTP. Neu dung -> xoa key va tra ve (khong throw).
     * Neu sai -> tang attemptCount (giu nguyen TTL con lai) roi throw loi phu hop.
     */
    public void verify(String purpose, String email, String submittedCode) {
        String otpKey = otpKey(purpose, email);
        String stored = redisTemplate.opsForValue().get(otpKey);

        if (stored == null) {
            throw new OtpExpiredException();
        }

        String[] parts = stored.split(":", 2);
        String correctCode = parts[0];
        int attempts = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;

        if (correctCode.equals(submittedCode)) {
            redisTemplate.delete(otpKey);
            return;
        }

        attempts++;
        if (attempts >= otpProperties.getMaxAttempts()) {
            redisTemplate.delete(otpKey);
            throw new OtpMaxAttemptsExceededException();
        }

        Long remainingTtl = redisTemplate.getExpire(otpKey);
        redisTemplate.opsForValue().set(otpKey, correctCode + ":" + attempts,
                Duration.ofSeconds(remainingTtl != null && remainingTtl > 0 ? remainingTtl : otpProperties.getTtlSeconds()));

        throw new InvalidOtpException(otpProperties.getMaxAttempts() - attempts);
    }

    private String otpKey(String purpose, String email) {
        return OTP_KEY_PREFIX + purpose + ":" + email;
    }

    private String cooldownKey(String purpose, String email) {
        return COOLDOWN_KEY_PREFIX + purpose + ":" + email;
    }
}