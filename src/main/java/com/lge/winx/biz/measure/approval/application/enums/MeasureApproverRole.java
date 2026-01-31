package com.lge.winx.biz.measure.approval.application.enums;

import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import java.util.function.Function;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 레벨 상향 승인 시 measure 기준 승인자 역할.
 * 순차/단일 승인 프로세스에서 다음 승인자 ID를 measure에서 조회할 때 사용.
 * role.code(01~06)와 매핑되는 Role enum 참조.
 */
@Getter
@RequiredArgsConstructor
public enum MeasureApproverRole {

    CONTROLLER("Module Controller", Role.MODULE_CONTROLLER, NodeMeasureDto::getModuleControllerId),
    MODULE_LEADER("Module Leader", Role.MODULE_LEADER, NodeMeasureDto::getModuleLeaderId),
    PMO("PMO", Role.PMO, NodeMeasureDto::getPmoId),
    ;

    private final String displayName;
    private final Role role;
    private final Function<NodeMeasureDto, Long> approverIdGetter;

    public Long getApproverId(NodeMeasureDto measure) {
        return measure != null ? approverIdGetter.apply(measure) : null;
    }

    /** role.code (01~06) */
    public String getRoleCode() {
        return role != null ? role.getCode() : null;
    }
}
