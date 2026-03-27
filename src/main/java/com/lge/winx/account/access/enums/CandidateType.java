package com.lge.winx.account.access.enums;

import com.lge.winx.account.user.enums.Role;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CandidateType {

    BOARD_COACH(Role.BOARD_COACH, true),
    MEASURE_OWNER(Role.MEASURE_OWNER, false),
    MODULE_LEADER(Role.MODULE_LEADER, false),
    MODULE_CONTROLLER(Role.MODULE_CONTROLLER, false),
    PMO(Role.PMO, false),
    APPROVER(Role.MODULE_CONTROLLER, false);

    private final Role minimumRole;
    private final boolean exactMatch;

    public String getRoleCode() {
        return minimumRole.getCode();
    }

    public int getMinimumRoleLevel() {
        return minimumRole.getLevel();
    }
}