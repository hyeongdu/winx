package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.NoticeAlarmNotifyCommand;

/**
 * 공지사항 알림 전송 UseCase.
 */
public interface NoticeAlarmNotifyUseCase {

    void notify(NoticeAlarmNotifyCommand command);
}
