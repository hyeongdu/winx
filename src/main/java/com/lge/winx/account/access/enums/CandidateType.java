package com.lge.winx.account.access.enums;

import com.lge.winx.account.user.enums.Role;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CandidateType {
    MEASURE_OWNER(Role.MEASURE_OWNER),
    APPROVER(Role.MODULE_CONTROLLER);

    private final Role minimumRole;
}
