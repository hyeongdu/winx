package com.lge.winx.content.notice.application;

import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import com.lge.winx.content.notice.application.dto.NoticeRolePermissionSaveCommand;
import com.lge.winx.content.notice.application.dto.NoticeSaveCommand;
import com.lge.winx.content.notice.application.port.NoticeCommandUseCase;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NoticeCommandService implements NoticeCommandUseCase {

    private static final String SYSTEM = "SYSTEM";

    private final NoticeQueryPort noticeQueryPort;
    private final NoticeCommandPort noticeCommandPort;
    private final NoticeRolePermissionCommandPort noticeRolePermissionCommandPort;

    @Override
    public void create(CreateNoticeV2Request request) {
        // 유스케이스: 공지사항을 생성하고, 이어서 공지에 대한 역할 권한을 등록한다.
        NoticeSaveCommand noticeCommand = NoticeSaveCommand.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(true)
//                .status(request.getStatus())
//                .targetBusinessIds(request.getTargetBusinessIds())
                .targetAudiences(request.getTargetAudiences())
                .regId(SYSTEM)
                .build();

        Long noticeId = noticeCommandPort.save(noticeCommand);
        saveRolePermissions(noticeId, request.getRoleCodes());
    }

    @Override
    public void update(Long noticeId, UpdateNoticeRequest request) {
        Notice notice = noticeQueryPort.findById(noticeId)
                .orElseThrow(
                        () -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Notice not found: " + noticeId));

        Boolean isActive = (request.getIsActive() != null) ? request.getIsActive() : notice.getIsActive();
        NoticeSaveCommand noticeCommand = NoticeSaveCommand.builder()
                .id(notice.getId())
                .title(request.getTitle())
                .content(request.getContent())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(isActive)
                .updId(SYSTEM)
                .build();

        Long savedNoticeId = noticeCommandPort.save(noticeCommand);

        noticeRolePermissionCommandPort.deleteByNoticeId(savedNoticeId);

        saveRolePermissions(savedNoticeId, request.getRoleCodes());
    }

    private void saveRolePermissions(Long noticeId, List<String> roleCodes) {
        List<String> sanitizedRoleCodes = sanitizeRoleCodes(roleCodes);
        if (sanitizedRoleCodes.isEmpty()) {
            return;
        }
        NoticeRolePermissionSaveCommand command = NoticeRolePermissionSaveCommand.builder()
                .noticeId(noticeId)
                .roleCodes(sanitizedRoleCodes)
                .regId(SYSTEM)
                .build();
        noticeRolePermissionCommandPort.saveAll(command);
    }

    private List<String> sanitizeRoleCodes(List<String> roleCodes) {
        if (roleCodes == null) {
            return Collections.emptyList();
        }
        return roleCodes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .distinct()
                .toList();
    }

}
