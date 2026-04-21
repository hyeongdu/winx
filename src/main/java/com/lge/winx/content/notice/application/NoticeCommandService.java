package com.lge.winx.content.notice.application;

import com.lge.winx.account.user.enums.Role;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.NoticeAttachmentResponse;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import com.lge.winx.content.notice.application.dto.NoticeRolePermissionSaveCommand;
import com.lge.winx.content.notice.application.dto.NoticeSaveCommand;
import com.lge.winx.content.notice.application.port.NoticeCommandUseCase;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionCommandPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NoticeCommandService implements NoticeCommandUseCase {

    private static final String SYSTEM = "SYSTEM";

    private final NoticeQueryPort noticeQueryPort;
    private final NoticeCommandPort noticeCommandPort;
    private final NoticeRolePermissionCommandPort noticeRolePermissionCommandPort;
    private final AttachmentCommandUseCase attachmentCommandUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId, 'NOTICE_EDIT')")
    public void create(CreateNoticeV2Request request, List<MultipartFile> files) {
        validateRoleCodes(request.getRoleCodes());
        List<String> targetRoles = request.getRoleCodes();
        boolean isAllRole = targetRoles != null && targetRoles.contains("999");

        String userId = ContextInfoUtil.getContextMemberNoToString();
        log.info("[Notice] create - requester: {}, request: {}", userId, request);

        // 유스케이스: 공지사항을 생성하고, 이어서 공지에 대한 역할 권한을 등록한다.
        NoticeSaveCommand noticeCommand = NoticeSaveCommand.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(request.isStatus()) // boolean 상태 적용
                .isAllRole(isAllRole) // ALL 여부 처리
                .nodeBusinessId(request.getBusinessId()) // 사업부ID 처리
                .regId(userId)
                .build();

        Long noticeId = noticeCommandPort.save(noticeCommand);

        // ALL이면 NoticeRolePermission 에는 데이터를 넣지 않는다.
        if (!isAllRole) {
            saveRolePermissions(userId, noticeId, targetRoles);
        }

        saveAttachments(noticeId, userId, files);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId, 'NOTICE_EDIT')")
    public void update(Long noticeId, UpdateNoticeRequest request, List<MultipartFile> files) {

        String userId = ContextInfoUtil.getContextMemberNoToString();
        log.info("[Notice] update - requester: {}, noticeId: {}, request: {}", userId, noticeId, request);

        validateRoleCodes(request.getRoleCodes());

        Notice notice = noticeQueryPort.findById(noticeId)
                .orElseThrow(
                        () -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Notice not found: " + noticeId));

        List<String> targetRoles = request.getRoleCodes();
        boolean isAllRole = targetRoles != null && targetRoles.contains("999");

        NoticeSaveCommand noticeCommand = NoticeSaveCommand.builder()
                .id(notice.getId())
                .title(request.getTitle())
                .content(request.getContent())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isActive(request.isStatus())
                .isAllRole(isAllRole)
                .nodeBusinessId(request.getBusinessId())
                .updId(userId)
                .build();

        Long savedNoticeId = noticeCommandPort.save(noticeCommand);

        noticeRolePermissionCommandPort.deleteByNoticeId(savedNoticeId);

        if (!isAllRole) {
            saveRolePermissions(userId, savedNoticeId, targetRoles);
        }

        List<Long> keepAttachmentIds = request.getAttachments() == null ? List.of()
                : request.getAttachments().stream()
                        .map(NoticeAttachmentResponse::attachmentId)
                        .toList();
        attachmentCommandUseCase.removeActiveExcluding(AttachmentTypeCode.NOTICE.getCode(), savedNoticeId, userId, keepAttachmentIds);
        saveAttachments(savedNoticeId, userId, files);
    }

    private void saveAttachments(Long noticeId, String userId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        AttachmentSaveCommand command = new AttachmentSaveCommand(AttachmentTypeCode.NOTICE.getCode(), noticeId, userId);
        files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .forEach(file -> attachmentCommandUseCase.saveUpload(command, file));
    }

    private void saveRolePermissions(String userId, Long noticeId, List<String> roleCodes) {
        List<String> sanitizedRoleCodes = sanitizeRoleCodes(roleCodes);
        if (sanitizedRoleCodes.isEmpty()) {
            return;
        }
        NoticeRolePermissionSaveCommand command = NoticeRolePermissionSaveCommand.builder()
                .noticeId(noticeId)
                .roleCodes(sanitizedRoleCodes)
                .regId(userId)
                .build();
        noticeRolePermissionCommandPort.saveAll(command);
    }

    private void validateRoleCodes(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return;
        }
        List<String> invalid = roleCodes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !"999".equals(code) && Role.fromCode(code) == null)
                .toList();
        if (!invalid.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "유효하지 않은 역할 코드입니다: " + invalid);
        }
    }

    private List<String> sanitizeRoleCodes(List<String> roleCodes) {
        if (roleCodes == null) {
            return Collections.emptyList();
        }
        return roleCodes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isEmpty())
                .filter(code -> !"999".equals(code)) // 방어코드: ALL(999)은 NoticeRolePermission에 저장하지 않음
                .distinct()
                .toList();
    }

}
