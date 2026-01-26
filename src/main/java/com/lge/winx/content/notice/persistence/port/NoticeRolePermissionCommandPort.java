package com.lge.winx.content.notice.persistence.port;

import com.lge.winx.content.notice.application.dto.NoticeRolePermissionSaveCommand;

public interface NoticeRolePermissionCommandPort {
    void saveAll(NoticeRolePermissionSaveCommand command);
    void deleteByNoticeId(Long noticeId);
}
