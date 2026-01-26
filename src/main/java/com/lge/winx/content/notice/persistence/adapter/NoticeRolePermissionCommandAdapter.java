package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.content.notice.application.dto.NoticeRolePermissionSaveCommand;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionCommandPort;
import com.lge.winx.content.notice.persistence.repository.NoticeJpaRepository;
import com.lge.winx.content.notice.persistence.repository.NoticeRolePermissionRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoticeRolePermissionCommandAdapter implements NoticeRolePermissionCommandPort {

    private final NoticeJpaRepository noticeJpaRepository;
    private final NoticeRolePermissionRepository noticeRolePermissionRepository;

    @Override
    public void saveAll(NoticeRolePermissionSaveCommand command) {
        if (command.getRoleCodes() == null || command.getRoleCodes().isEmpty()) {
            return;
        }
        Notice notice = noticeJpaRepository.findById(command.getNoticeId())
                .orElseThrow(() -> new IllegalArgumentException("Notice not found: " + command.getNoticeId()));

        var permissions = command.getRoleCodes().stream()
                .map(roleCode -> toPermission(notice, roleCode, command))
                .toList();
        noticeRolePermissionRepository.saveAll(permissions);
    }

    @Override
    public void deleteByNoticeId(Long noticeId) {
        noticeRolePermissionRepository.deleteAllByNoticeId(noticeId);
    }

    private NoticeRolePermission toPermission(Notice notice, String roleCode, NoticeRolePermissionSaveCommand command) {
        NoticeRolePermission permission = new NoticeRolePermission();
        permission.setNotice(notice);
        permission.setRoleCode(roleCode);
        permission.setIsAccessible(true);
        permission.setRegId(command.getRegId());
        permission.setRegDtm(command.getRegDtm() != null ? command.getRegDtm() : LocalDateTime.now());
        return permission;
    }
}
