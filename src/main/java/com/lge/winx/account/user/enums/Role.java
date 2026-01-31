package com.lge.winx.account.user.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 역할 코드 (role.code)
 */
@Getter
@RequiredArgsConstructor
public enum Role {

    BOARD_COACH("01", "Board Coach"),
    MEASURE_OWNER("02", "Measure Owner"),
    MODULE_CONTROLLER("03", "Module Controller"),
    MODULE_LEADER("04", "Module Leader"),
    PMO("05", "PMO"),
    ADMIN("06", "Admin"),
    ;

    private final String code;
    private final String name;

    public static Role fromCode(String code) {
        if (code == null) return null;
        for (Role r : values()) {
            if (r.code.equals(code)) return r;
        }
        return null;
    }
}
