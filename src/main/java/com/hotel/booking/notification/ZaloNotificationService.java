package com.hotel.booking.notification;

import com.hotel.booking.config.ZaloProperties;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Gui thong bao qua Zalo ZNS (Zalo Notification Service) - muc 13.3 tai
 * lieu thiet ke.
 *
 * De dung THAT, can: (1) tao Zalo Official Account, (2) dang ky va cho
 * duyet ZNS Template cho tung loai thong bao, (3) lay access_token cua OA
 * (co han su dung ngan, can refresh_token de tu lam moi - phan nay chua
 * trien khai, danh cho cai tien sau).
 *
 * Khi app.zalo.enabled=false (mac dinh, vi chua co OA that de demo), method
 * se KHONG goi HTTP that ma chi log lai noi dung se gui - giup luong
 * NotificationService/BookingConfirmedEvent van chay dung end-to-end trong
 * moi truong dev/demo ma khong can OA that.
 */
@Service
public class ZaloNotificationService {

    private static final Logger log = LoggerFactory.getLogger(ZaloNotificationService.class);

    private final RestTemplate restTemplate;
    private final ZaloProperties zaloProperties;

    public ZaloNotificationService(ZaloProperties zaloProperties) {
        this.zaloProperties = zaloProperties;
        this.restTemplate = new RestTemplate();
    }

    /**
     * @return true neu gui thanh cong (hoac gia lap thanh cong khi dang o che do disabled)
     */
    public boolean sendZns(String phone, String templateId, Map<String, Object> templateData) {
        if (!zaloProperties.isEnabled() || phone == null || phone.isBlank()) {
            log.info("[Zalo ZNS - CHE DO GIA LAP] phone={}, templateId={}, data={}", phone, templateId, templateData);
            return true;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("access_token", zaloProperties.getAccessToken());
            headers.set("Content-Type", "application/json");

            Map<String, Object> body = Map.of(
                    "phone", phone,
                    "template_id", templateId,
                    "template_data", templateData);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    zaloProperties.getApiBaseUrl(), new HttpEntity<>(body, headers), Map.class);

            boolean success = response.getStatusCode() == HttpStatus.OK;
            if (!success) {
                log.warn("Gui Zalo ZNS that bai, response={}", response.getBody());
            }
            return success;
        } catch (Exception ex) {
            log.error("Loi khi goi Zalo ZNS API: {}", ex.getMessage(), ex);
            return false;
        }
    }
}