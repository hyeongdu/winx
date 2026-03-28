package com.lge.winx.account.user.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 역할 코드 (role.code).
 * level: 권한 단계(숫자가 클수록 상위). 비교·정렬용.
 */
@Getter
@RequiredArgsConstructor
public enum Role {

    BOARD_COACH("01", "Board Coach", 1),
    MEASURE_OWNER("02", "Measure Owner", 2),
    MODULE_CONTROLLER("03", "Module Controller", 3),
    MODULE_LEADER("04", "Module Leader", 4),
    PMO("05", "PMO", 5),
    ADMIN("06", "Admin", 6),
    ;

    private final String code;
    private final String name;
    private final int level;

    public static Role fromCode(String code) {
        if (code == null) return null;
        for (Role r : values()) {
            if (r.code.equals(code)) return r;
        }
        return null;
    }

    public static Set<Role> valuesByLevelLessOrEqual(Role role) {
        if (role == null) {
            return Set.of();
        }
        return Arrays.stream(values())
                .filter(candidate -> candidate.level <= role.level)
                .collect(Collectors.toSet());
    }

    public static Role fromName(String name) {
        if (name == null) return null;
        for (Role r : values()) {
            if (r.name.equals(name)) return r;
        }
        return null;
    }
}
