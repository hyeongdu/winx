package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.common.enums.ComAlarmActionCode;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AlarmHeaderItem {

    private final Long id;
    private final Long businessId;
    private final Long measureId;
    private final ComAlarmActionCode alarmActionCode;
    private final String title;
    private final String message;
    private final LocalDateTime regDtm;
}

