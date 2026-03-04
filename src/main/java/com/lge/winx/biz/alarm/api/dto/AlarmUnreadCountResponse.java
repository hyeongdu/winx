package com.lge.winx.biz.alarm.api.dto;

import lombok.Getter;

@Getter
public class AlarmUnreadCountResponse {

    private final long unreadCount;

    public AlarmUnreadCountResponse(long unreadCount) {
        this.unreadCount = unreadCount;
    }

    public static AlarmUnreadCountResponse of(long count) {
        return new AlarmUnreadCountResponse(count);
    }
}
