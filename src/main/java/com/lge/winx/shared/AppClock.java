package com.lge.winx.shared;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.Getter;

@Getter
public class AppClock {

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Seoul");

    private AppClock() {
    }

    public static ZoneId getDefaultZoneId() {
        return DEFAULT_ZONE;
    }

    public static LocalDate today() {
        return LocalDate.now(DEFAULT_ZONE);
    }

    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now(DEFAULT_ZONE);
    }
}
