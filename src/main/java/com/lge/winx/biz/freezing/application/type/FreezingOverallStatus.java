package com.lge.winx.biz.freezing.application.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum FreezingOverallStatus {
    SCHEDULED("예정"),
    IN_PROGRESS("진행 중"),
    PAUSED("일시정지"),
    TERMINATED("종료됨");

    private final String description;
}
