package com.hotel.booking.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.zalo")
public class ZaloProperties {

    /** Mac dinh false vi can dang ky Zalo OA + duyet ZNS Template truoc khi dung that (muc 13.3) */
    private boolean enabled = false;

    private String accessToken;
    private String bookingConfirmTemplateId;
    private String paymentSuccessTemplateId;
    private String apiBaseUrl = "https://business.openapi.zalo.me/message/template";
}