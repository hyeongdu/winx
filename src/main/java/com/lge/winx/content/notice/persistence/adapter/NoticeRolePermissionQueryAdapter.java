package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionQueryPort;
import com.lge.winx.content.notice.persistence.repository.NoticeRolePermissionRepository;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoticeRolePermissionQueryAdapter implements NoticeRolePermissionQueryPort {

    private final NoticeRolePermissionRepository noticeRolePermissionRepository;

    @Override
    public List<NoticeRolePermission> findByNoticeIds(Collection<Long> noticeIds) {
        return noticeRolePermissionRepository.findByNotice_IdIn(noticeIds);
    }
}
