package com.hotel.booking.payment.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotel.booking.config.VNPayProperties;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class VNPayGatewayServiceTest {

    private VNPayGatewayService gatewayService;

    @BeforeEach
    void setUp() {
        VNPayProperties props = new VNPayProperties();
        props.setTmnCode("TESTTMN01");
        props.setHashSecret("SuperSecretVNPayKeyForUnitTesting123456");
        props.setPayUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        props.setReturnUrl("http://localhost:3000/payment/vnpay-return");
        props.setExpireMinutes(15);

        gatewayService = new VNPayGatewayService(props);
    }

    private Map<String, String> parseQueryParams(String url) {
        String query = URI.create(url).getRawQuery();
        Map<String, String> result = new HashMap<>();
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String val = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            result.put(key, val);
        }
        return result;
    }

    @Nested
    @DisplayName("buildPaymentUrl() - Tao URL thanh toan VNPay")
    class BuildPaymentUrlTests {

        @Test
        @DisplayName("Sinh URL day du tham so VNPay va chu ky tu xac thuc hop le")
        void buildPaymentUrl_ValidParamsAndSelfVerifiableSignature() {
            String url = gatewayService.buildPaymentUrl(
                    new BigDecimal("1500000"),
                    "BK-20261204-ABCD-1733300000000",
                    "Thanh toan booking BK-20261204-ABCD",
                    "127.0.0.1");

            assertThat(url).startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?");

            Map<String, String> params = parseQueryParams(url);
            assertThat(params.get("vnp_Version")).isEqualTo("2.1.0");
            assertThat(params.get("vnp_Command")).isEqualTo("pay");
            assertThat(params.get("vnp_TmnCode")).isEqualTo("TESTTMN01");
            assertThat(params.get("vnp_Amount")).isEqualTo("150000000"); // 1,500,000 * 100
            assertThat(params.get("vnp_CurrCode")).isEqualTo("VND");
            assertThat(params.get("vnp_TxnRef")).isEqualTo("BK-20261204-ABCD-1733300000000");
            assertThat(params.get("vnp_ReturnUrl")).isEqualTo("http://localhost:3000/payment/vnpay-return");
            assertThat(params.get("vnp_IpAddr")).isEqualTo("127.0.0.1");
            assertThat(params.get("vnp_SecureHash")).isNotBlank();

            // Chu ky tu buildPaymentUrl phai pass verifySignature
            assertThat(gatewayService.verifySignature(params)).isTrue();
        }
    }

    @Nested
    @DisplayName("verifySignature() - Xac thuc chu ky HMAC-SHA512")
    class VerifySignatureTests {

        @Test
        @DisplayName("Thieu vnp_SecureHash -> tra ve false")
        void verifySignature_MissingHash_ReturnsFalse() {
            Map<String, String> params = Map.of(
                    "vnp_TxnRef", "BK-001",
                    "vnp_Amount", "10000000");

            assertThat(gatewayService.verifySignature(params)).isFalse();
        }

        @Test
        @DisplayName("Tham so bi sua doi (gia mao so tien) -> tra ve false")
        void verifySignature_TamperedAmount_ReturnsFalse() {
            String url = gatewayService.buildPaymentUrl(
                    new BigDecimal("2000000"), "BK-002", "Order BK-002", "10.0.0.1");
            Map<String, String> params = parseQueryParams(url);
            params.put("vnp_Amount", "100"); // gia mao so tien nho hon

            assertThat(gatewayService.verifySignature(params)).isFalse();
        }

        @Test
        @DisplayName("Ho tro chu ky viet hoa (case-insensitive) va bo qua vnp_SecureHashType")
        void verifySignature_UppercaseHashAndHashTypeIgnored_ReturnsTrue() {
            String url = gatewayService.buildPaymentUrl(
                    new BigDecimal("500000"), "BK-003", "Order BK-003", "10.0.0.1");
            Map<String, String> params = parseQueryParams(url);
            params.put("vnp_SecureHash", params.get("vnp_SecureHash").toUpperCase());
            params.put("vnp_SecureHashType", "HMACSHA512");

            assertThat(gatewayService.verifySignature(params)).isTrue();
        }
    }
}
