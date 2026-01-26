package com.lge.winx.content.notice.persistence.port;

import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import java.util.Collection;
import java.util.List;

public interface NoticeRolePermissionQueryPort {
    List<NoticeRolePermission> findByNoticeIds(Collection<Long> noticeIds);
}
