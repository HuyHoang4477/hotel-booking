package com.hotel.booking.otp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.common.exception.InvalidOtpException;
import com.hotel.booking.common.exception.OtpExpiredException;
import com.hotel.booking.common.exception.OtpMaxAttemptsExceededException;
import com.hotel.booking.common.exception.OtpResendCooldownException;
import com.hotel.booking.config.OtpProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOperations;
    @Mock private OtpProperties otpProperties;

    @InjectMocks private OtpService otpService;

    private static final String PURPOSE = OtpPurpose.REGISTER;
    private static final String EMAIL = "test@gmail.com";
    private static final String OTP_KEY = "otp:register:test@gmail.com";
    private static final String COOLDOWN_KEY = "otp:cooldown:register:test@gmail.com";

    @Nested
    @DisplayName("generate() - Sinh OTP moi (atomic cooldown SETNX)")
    class GenerateTests {

        @Test
        @DisplayName("Sinh OTP thanh cong -> tra ve ma 6 so, luu vao Redis")
        void sinhOtpThanhCong() {
            when(redisTemplate.opsForValue()).thenReturn(valueOperations);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);
            when(otpProperties.getResendCooldownSeconds()).thenReturn(60L);
            when(valueOperations.setIfAbsent(COOLDOWN_KEY, "1", Duration.ofSeconds(60))).thenReturn(true);

            String otp = otpService.generate(PURPOSE, EMAIL);

            assertThat(otp).matches("\\d{6}");
            verify(valueOperations).set(eq(OTP_KEY), eq(otp + ":0"), eq(Duration.ofSeconds(300)));
            verify(valueOperations).setIfAbsent(eq(COOLDOWN_KEY), eq("1"), eq(Duration.ofSeconds(60)));
        }

        @Test
        @DisplayName("Con trong thoi gian cooldown -> nem OtpResendCooldownException")
        void sinhOtp_ConCooldown() {
            when(redisTemplate.opsForValue()).thenReturn(valueOperations);
            when(otpProperties.getResendCooldownSeconds()).thenReturn(60L);
            when(valueOperations.setIfAbsent(COOLDOWN_KEY, "1", Duration.ofSeconds(60))).thenReturn(false);
            when(redisTemplate.getExpire(COOLDOWN_KEY)).thenReturn(45L);

            assertThatThrownBy(() -> otpService.generate(PURPOSE, EMAIL))
                    .isInstanceOf(OtpResendCooldownException.class);
        }
    }

    @Nested
    @DisplayName("verify() - Xac thuc OTP atomic bang Redis Lua script")
    class VerifyTests {

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("OTP dung (script tra 0) -> thanh cong khong throw")
        void otpDung() {
            when(otpProperties.getMaxAttempts()).thenReturn(5);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);
            when(redisTemplate.execute(any(RedisScript.class), eq(List.of(OTP_KEY)), eq("123456"), eq("5"), eq("300")))
                    .thenReturn(0L);

            otpService.verify(PURPOSE, EMAIL, "123456");

            verify(redisTemplate).execute(any(RedisScript.class), eq(List.of(OTP_KEY)), eq("123456"), eq("5"), eq("300"));
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("OTP het han (script tra -1) -> nem OtpExpiredException")
        void otpHetHan() {
            when(otpProperties.getMaxAttempts()).thenReturn(5);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);
            when(redisTemplate.execute(any(RedisScript.class), eq(List.of(OTP_KEY)), eq("123456"), eq("5"), eq("300")))
                    .thenReturn(-1L);

            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "123456"))
                    .isInstanceOf(OtpExpiredException.class);
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("OTP sai con luot thu (script tra 4) -> nem InvalidOtpException")
        void otpSai_ConLanNhap() {
            when(otpProperties.getMaxAttempts()).thenReturn(5);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);
            when(redisTemplate.execute(any(RedisScript.class), eq(List.of(OTP_KEY)), eq("999999"), eq("5"), eq("300")))
                    .thenReturn(4L);

            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "999999"))
                    .isInstanceOf(InvalidOtpException.class);
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("OTP sai het luot (script tra -2) -> nem OtpMaxAttemptsExceededException")
        void otpSai_HetLanNhap() {
            when(otpProperties.getMaxAttempts()).thenReturn(5);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);
            when(redisTemplate.execute(any(RedisScript.class), eq(List.of(OTP_KEY)), eq("000000"), eq("5"), eq("300")))
                    .thenReturn(-2L);

            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "000000"))
                    .isInstanceOf(OtpMaxAttemptsExceededException.class);
        }
    }
}
