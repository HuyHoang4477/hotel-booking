package com.hotel.booking.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Danh sach origin FE duoc phep goi API (CORS). Doc tu bien moi truong de
 * de dang doi khi deploy (dev: localhost:3000, production: domain that).
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.cors")
public class CorsProperties {

    private List<String> allowedOrigins = List.of("http://localhost:3000");
}