package com.hotel.booking.otp;

import com.hotel.booking.common.exception.InvalidOtpException;
import com.hotel.booking.common.exception.OtpExpiredException;
import com.hotel.booking.common.exception.OtpMaxAttemptsExceededException;
import com.hotel.booking.common.exception.OtpResendCooldownException;
import com.hotel.booking.config.OtpProperties;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

/**
 * Quan ly OTP hoan toan trong Redis (khong tao entity DB) vi vong doi rat
 * ngan - xem muc 14.2 tai lieu thiet ke.
 *
 * Key chinh:    otp:{purpose}:{email}           value = "{code}:{attemptCount}"  TTL = ttlSeconds
 * Key cooldown: otp:cooldown:{purpose}:{email}  value = "1"                      TTL = resendCooldownSeconds
 *
 * Dung Redis Lua Script (atomic) trong verify() de loai bo hoan toan TOCTOU
 * race condition khi co nhieu request thu OTP song song.
 */
@Service
public class OtpService {

    private static final String OTP_KEY_PREFIX = "otp:";
    private static final String COOLDOWN_KEY_PREFIX = "otp:cooldown:";
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Tra ve:
     *   0   -> OTP dung, key da duoc xoa
     *  -1   -> OTP het han / khong ton tai
     *  -2   -> Vuot qua so lan thu toi da, key da duoc xoa
     *  > 0  -> OTP sai, gia tri la so lan thu con lai (attemptCount da tang atomic)
     */
    private static final DefaultRedisScript<Long> VERIFY_OTP_SCRIPT;

    static {
        VERIFY_OTP_SCRIPT = new DefaultRedisScript<>();
        VERIFY_OTP_SCRIPT.setResultType(Long.class);
        VERIFY_OTP_SCRIPT.setScriptText(
                "local stored = redis.call('GET', KEYS[1]) "
                + "if not stored then return -1 end "
                + "local sep = string.find(stored, ':', 1, true) "
                + "local code = sep and string.sub(stored, 1, sep - 1) or stored "
                + "local attempts = sep and tonumber(string.sub(stored, sep + 1)) or 0 "
                + "local maxAttempts = tonumber(ARGV[2]) "
                + "local fallbackTtl = tonumber(ARGV[3]) "
                + "if code == ARGV[1] then "
                + "  redis.call('DEL', KEYS[1]) "
                + "  return 0 "
                + "end "
                + "attempts = attempts + 1 "
                + "if attempts >= maxAttempts then "
                + "  redis.call('DEL', KEYS[1]) "
                + "  return -2 "
                + "end "
                + "local ttl = redis.call('TTL', KEYS[1]) "
                + "if ttl <= 0 then ttl = fallbackTtl end "
                + "redis.call('SET', KEYS[1], code .. ':' .. attempts, 'EX', ttl) "
                + "return maxAttempts - attempts"
        );
    }

    private final StringRedisTemplate redisTemplate;
    private final OtpProperties otpProperties;

    public OtpService(StringRedisTemplate redisTemplate, OtpProperties otpProperties) {
        this.redisTemplate = redisTemplate;
        this.otpProperties = otpProperties;
    }

    /**
     * Sinh OTP moi va luu vao Redis (dung SETNX atomic cho cooldown de chong spam song song).
     *
     * @return ma OTP 6 so vua sinh, de caller truyen cho EmailService gui di
     */
    public String generate(String purpose, String email) {
        String cooldownKey = cooldownKey(purpose, email);
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                cooldownKey, "1", Duration.ofSeconds(otpProperties.getResendCooldownSeconds()));
        if (!Boolean.TRUE.equals(acquired)) {
            Long ttl = redisTemplate.getExpire(cooldownKey);
            throw new OtpResendCooldownException(
                    ttl != null && ttl > 0 ? ttl : otpProperties.getResendCooldownSeconds());
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String otpKey = otpKey(purpose, email);
        redisTemplate.opsForValue().set(otpKey, code + ":0", Duration.ofSeconds(otpProperties.getTtlSeconds()));

        return code;
    }

    /**
     * Xac thuc OTP atomic bang Lua script trong Redis.
     */
    public void verify(String purpose, String email, String submittedCode) {
        String otpKey = otpKey(purpose, email);
        Long result = redisTemplate.execute(
                VERIFY_OTP_SCRIPT,
                List.of(otpKey),
                submittedCode == null ? "" : submittedCode,
                String.valueOf(otpProperties.getMaxAttempts()),
                String.valueOf(otpProperties.getTtlSeconds()));

        if (result == null || result == -1L) {
            throw new OtpExpiredException();
        }
        if (result == 0L) {
            return;
        }
        if (result == -2L) {
            throw new OtpMaxAttemptsExceededException();
        }
        throw new InvalidOtpException(result.intValue());
    }

    private String otpKey(String purpose, String email) {
        return OTP_KEY_PREFIX + purpose + ":" + email;
    }

    private String cooldownKey(String purpose, String email) {
        return COOLDOWN_KEY_PREFIX + purpose + ":" + email;
    }
}
