package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import lombok.Builder;
import lombok.Getter;

/**
 * Measure 생성(IL0 승인) 상태 변경 알림 전송 명령.
 */
@Getter
@Builder
public class MeasureCreatedStatusChangeAlarmNotifyCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;      // Measure PK (id)
    private final String measureTrackingId;       // Measure Tracking ID (예: M00001)
    private final String measureName;
    private final String measureOwnerId;      // 수신자 (Measure Owner) ID
    private final NodePathContextDto nodePathContext;   // Measure 경로 컨텍스트 (Module, Workstream, Project, Initiative 등)
}

