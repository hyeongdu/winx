package com.lge.winx.biz.syslog.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 시스템 로그 저장 시 넘길 값.
 * log_detail은 호출 측에서 조합해 넣거나, 상세 전용 UseCase에서 enum 기반으로 조합한다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemLogSaveCommand {

    private String ip;
    private Long nodeMeasureId;
    private Long nodeBusinessId;
    private String systemLogActionTypeCode;
    private String systemLogMenuTypeCode;
    private String logDetail;
    private String logDetailEn;
    private String regId;
}
