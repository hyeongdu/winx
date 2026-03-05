package com.lge.winx.biz.alarm.application.port;

import com.lge.winx.biz.alarm.application.dto.AlarmHeaderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AlarmUnreadListQueryUseCase {

    Page<AlarmHeaderItem> getMyUnread(Long businessId, Pageable pageable, String lang);
}

