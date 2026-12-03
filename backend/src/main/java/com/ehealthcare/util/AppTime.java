package com.ehealthcare.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** "Today" and "now" in the clinic's time zone (app.timezone, default Asia/Kolkata), not the server's. */
@Component
public class AppTime {

    private final ZoneId zone;

    public AppTime(@Value("${app.timezone:Asia/Kolkata}") String zoneId) {
        this.zone = ZoneId.of(zoneId);
    }

    public LocalDate today() {
        return LocalDate.now(zone);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(zone);
    }
}
