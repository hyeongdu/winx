package com.lge.winx.content.notice.persistence.port;

import com.lge.winx.content.notice.application.dto.NoticeSaveCommand;

public interface NoticeCommandPort {
    Long save(NoticeSaveCommand command);
    void deactivate(Long noticeId);
}
