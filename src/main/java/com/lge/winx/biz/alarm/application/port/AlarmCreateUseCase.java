package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.AlarmCreateCommand;

public interface AlarmCreateUseCase {
    void createAlarms(AlarmCreateCommand command);
}
