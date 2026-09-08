package com.hotel.booking.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.availability")
public class AvailabilityProperties {

    /** So ngay ke tu hom nay se duoc khoi tao san trong Availability Matrix */
    private int initHorizonDays = 365;
}