package com.lge.winx.biz.alarm.application.dto;

import com.lge.winx.common.enums.ComAlarmActionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AlarmCreateCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;
    private final ComAlarmActionCode alarmActionCode;
    private final String title;
    private final String titleEn;
    private final String message;
    private final String messageEn;
    private final List<String> receiverIds;
    private final String regId;
}
