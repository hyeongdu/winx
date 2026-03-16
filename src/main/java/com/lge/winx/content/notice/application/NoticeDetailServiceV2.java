package com.lge.winx.content.notice.application;

import com.lge.winx.content.notice.api.dto.NoticeDetailResponse;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.content.notice.application.port.NoticeDetailUseCase;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeDetailServiceV2 implements NoticeDetailUseCase {

    private final NoticeQueryPort noticeQueryPort;
    private final NoticeRolePermissionQueryPort noticeRolePermissionQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public NoticeDetailResponse getNoticeDetail(Long noticeId) {
        Notice notice = noticeQueryPort.findById(noticeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Notice not found: " + noticeId));

        List<String> roleCodes = Collections.emptyList();
        if (!Boolean.TRUE.equals(notice.getIsAllRole())) {
            roleCodes = noticeRolePermissionQueryPort.findByNoticeIds(List.of(noticeId))
                    .stream()
                    .map(NoticeRolePermission::getRoleCode)
                    .toList();
        }

        String regName = resolveRegName(notice.getRegId());
        return toResponse(notice, roleCodes, regName);
    }

    private String resolveRegName(String regId) {
        if (regId == null) return null;
        try {
            Long userId = Long.parseLong(regId);
            return userExistenceUseCase.findById(userId)
                    .map(user -> user.getName() != null && !user.getName().isBlank()
                            ? user.getName() : regId)
                    .orElse(regId);
        } catch (NumberFormatException e) {
            return regId;
        }
    }

    private NoticeDetailResponse toResponse(Notice notice, List<String> roleCodes, String regName) {
        NoticeDetailResponse response = new NoticeDetailResponse();
        response.setId(notice.getId());
        response.setBusinessId(notice.getNodeBusinessId());
        response.setTitle(notice.getTitle());
        response.setContent(notice.getContent());
        response.setStartDate(notice.getStartDate());
        response.setEndDate(notice.getEndDate());
        response.setIsAllRole(notice.getIsAllRole());
        response.setIsActive(notice.getIsActive());
        response.setRoleCodes(roleCodes);
        response.setRegName(regName);
        response.setRegDate(notice.getRegDtm());
        return response;
    }
}
