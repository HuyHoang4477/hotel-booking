package com.hotel.booking.otp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.booking.common.exception.InvalidOtpException;
import com.hotel.booking.common.exception.OtpExpiredException;
import com.hotel.booking.common.exception.OtpMaxAttemptsExceededException;
import com.hotel.booking.common.exception.OtpResendCooldownException;
import com.hotel.booking.config.OtpProperties;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/**
 * ===================================================================
 *   UNIT TEST cho OtpService (Quan ly OTP trong Redis)
 * ===================================================================
 *
 *  OtpService quan ly TOAN BO vong doi cua ma OTP:
 *  - generate()  = Sinh ma OTP 6 so, luu vao Redis voi TTL
 *  - verify()    = Kiem tra OTP nhap vao co dung khong
 *
 *  Co che bao ve:
 *  1. COOLDOWN   = Sau khi gui OTP, phai doi X giay moi gui lai (chong spam)
 *  2. MAX ATTEMPT = Nhap sai qua N lan -> xoa OTP, bat dang ky lai
 *  3. TTL        = OTP het han sau Y giay (key tu xoa trong Redis)
 *
 *  Du lieu trong Redis:
 *  - Key OTP:      otp:{purpose}:{email}     value = "{code}:{attemptCount}"
 *  - Key cooldown: otp:cooldown:{purpose}:{email}  value = "1"
 *
 *  Vi du: otp:register:test@gmail.com = "123456:2" (OTP la 123456, da nhap sai 2 lan)
 * ===================================================================
 */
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

    void setUp() {
        // StringRedisTemplate.opsForValue() tra ve ValueOperations mock
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: SINH OTP (generate)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("generate() - Sinh OTP moi")
    class GenerateTests {

        @Test
        @DisplayName("Sinh OTP thanh cong -> tra ve ma 6 so, luu vao Redis")
        void sinhOtpThanhCong() {
            setUp();
            // Khong co cooldown key trong Redis -> cho phep sinh OTP
            when(redisTemplate.hasKey(COOLDOWN_KEY)).thenReturn(false);
            when(otpProperties.getTtlSeconds()).thenReturn(300L);              // 5 phut
            when(otpProperties.getResendCooldownSeconds()).thenReturn(60L);   // 60 giay cooldown

            String otp = otpService.generate(PURPOSE, EMAIL);

            // 1) Ma OTP phai la chuoi 6 so
            assertThat(otp).matches("\\d{6}");

            // 2) OTP duoc luu vao Redis voi format "{code}:0" (0 = chua co lan nhap sai nao)
            //    va co TTL 300 giay
            verify(valueOperations).set(
                    eq(OTP_KEY),
                    eq(otp + ":0"),
                    eq(Duration.ofSeconds(300)));

            // 3) Cooldown key duoc tao (ngan gui lai trong 60 giay)
            verify(valueOperations).set(
                    eq(COOLDOWN_KEY),
                    eq("1"),
                    eq(Duration.ofSeconds(60)));
        }

        @Test
        @DisplayName("Con trong thoi gian cooldown -> nem OtpResendCooldownException")
        void sinhOtp_ConCooldown() {
            // Cooldown key con ton tai -> chua het cooldown
            when(redisTemplate.hasKey(COOLDOWN_KEY)).thenReturn(true);
            when(redisTemplate.getExpire(COOLDOWN_KEY)).thenReturn(45L);  // con 45 giay

            assertThatThrownBy(() -> otpService.generate(PURPOSE, EMAIL))
                    .isInstanceOf(OtpResendCooldownException.class);
        }
    }

    // ═══════════════════════════════════════════════════════════
    //   NHOM TEST: XAC THUC OTP (verify)
    // ═══════════════════════════════════════════════════════════
    @Nested
    @DisplayName("verify() - Xac thuc OTP")
    class VerifyTests {
        @BeforeEach
        void prepareValueOperations() {
            setUp();
        }

        @Test
        @DisplayName("OTP dung -> xoa key, KHONG throw (thanh cong)")
        void otpDung() {
            // Redis tra ve OTP "123456" voi 0 lan nhap sai
            when(valueOperations.get(OTP_KEY)).thenReturn("123456:0");

            // Khong throw = thanh cong
            otpService.verify(PURPOSE, EMAIL, "123456");

            // OTP key duoc xoa sau khi xac thuc thanh cong
            verify(redisTemplate).delete(OTP_KEY);
        }

        @Test
        @DisplayName("OTP da het han (key khong ton tai trong Redis) -> nem OtpExpiredException")
        void otpHetHan() {
            when(valueOperations.get(OTP_KEY)).thenReturn(null);  // Key khong ton tai

            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "123456"))
                    .isInstanceOf(OtpExpiredException.class);
        }

        @Test
        @DisplayName("OTP sai lan 1 (con 4 lan) -> nem InvalidOtpException, tang attemptCount")
        void otpSai_ConLanNhap() {
            when(valueOperations.get(OTP_KEY)).thenReturn("123456:0");  // OTP dung la 123456
            when(otpProperties.getMaxAttempts()).thenReturn(5);
            when(redisTemplate.getExpire(OTP_KEY)).thenReturn(200L);  // con 200 giay

            // Nhap sai: 999999 thay vi 123456
            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "999999"))
                    .isInstanceOf(InvalidOtpException.class);

            // attemptCount tang tu 0 -> 1, giu nguyen TTL
            verify(valueOperations).set(
                    eq(OTP_KEY),
                    eq("123456:1"),
                    eq(Duration.ofSeconds(200)));
        }

        @Test
        @DisplayName("OTP sai lan cuoi cung -> xoa key, nem OtpMaxAttemptsExceededException")
        void otpSai_HetLanNhap() {
            // Da nhap sai 4 lan roi (0-indexed: attempts = 4)
            when(valueOperations.get(OTP_KEY)).thenReturn("123456:4");
            when(otpProperties.getMaxAttempts()).thenReturn(5);

            // Nhap sai lan thu 5 (lan cuoi)
            assertThatThrownBy(() -> otpService.verify(PURPOSE, EMAIL, "000000"))
                    .isInstanceOf(OtpMaxAttemptsExceededException.class);

            // Key bi xoa (bat buoc dang ky lai de lay OTP moi)
            verify(redisTemplate).delete(OTP_KEY);
        }
    }
}
