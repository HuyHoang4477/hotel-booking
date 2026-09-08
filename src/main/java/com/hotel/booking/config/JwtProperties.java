package com.hotel.booking.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    /* Toi thieu 32 ky tu*/
    private String secret;

    private long accessTokenExpMinutes = 30;

    private long refreshTokenExpDays = 7;
}
