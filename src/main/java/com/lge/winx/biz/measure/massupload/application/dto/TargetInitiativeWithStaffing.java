package com.lge.winx.biz.measure.massupload.application.dto;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Mass Upload Apply 전용: 타깃 Initiative 경로 + Initiative에서 상속한 staffing.
 * <p>공용 InitiativeContextDto는 수정하지 않고, staffing만 이 DTO에서 보관.</p>
 */
@Getter
@RequiredArgsConstructor
public class TargetInitiativeWithStaffing {

    private final InitiativeContextDto initiativeContext;
    private final Long pmoId;
    private final Long moduleLeaderId;
    private final Long moduleControllerId;
    private final Long boardCoachId;

    /** Measure 생성 시 staffing 4명이 모두 있으면 true. */
    public boolean hasStaffing() {
        return pmoId != null && moduleLeaderId != null && moduleControllerId != null && boardCoachId != null;
    }
}
