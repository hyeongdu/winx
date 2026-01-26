package com.lge.winx.content.notice.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NoticeRolePermissionSaveCommand {
    private final Long noticeId;
    private final List<String> roleCodes;
    private final String regId;
    private final LocalDateTime regDtm;
}
