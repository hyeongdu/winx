package com.lge.winx.biz.alarm.application.port;

public interface AlarmUnreadCountQueryUseCase {

    long getMyUnreadCount(Long businessId);
}

