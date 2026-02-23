package com.lge.winx.biz.alarm.persistence.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AlarmSaveRowCommand {

    private final Long nodeBusinessId;
    private final Long nodeMeasureId;
    private final String alarmActionCode;
    private final String receiverId;
    private final String title;
    private final String titleEn;
    private final String message;
    private final String messageEn;
    private final Boolean isRead;
    private final LocalDateTime readDtm;
    private final LocalDateTime regDtm;
    private final String regId;
}
