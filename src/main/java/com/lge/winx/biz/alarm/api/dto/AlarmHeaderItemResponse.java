package com.lge.winx.biz.alarm.api.dto;

import com.lge.winx.biz.alarm.application.dto.AlarmHeaderItem;
import com.lge.winx.common.enums.ComAlarmActionCode;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AlarmHeaderItemResponse {

    private final Long id;
    private final Long businessId;
    private final Long measureId;
    private final String typeCode;
    private final String typeName;
    private final String typeNameEn;
    private final String title;
    private final String message;
    private final LocalDateTime regDtm;

    public static AlarmHeaderItemResponse from(AlarmHeaderItem item) {
        ComAlarmActionCode actionCode = item.getAlarmActionCode();
        return AlarmHeaderItemResponse.builder()
                .id(item.getId())
                .businessId(item.getBusinessId())
                .measureId(item.getMeasureId())
                .typeCode(actionCode.getCode())
                .typeName(actionCode.getName())
                .typeNameEn(actionCode.getNameEn())
                .title(item.getTitle())
                .message(item.getMessage())
                .regDtm(item.getRegDtm())
                .build();
    }
}

