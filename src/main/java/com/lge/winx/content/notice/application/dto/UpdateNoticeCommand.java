package com.lge.winx.content.notice.application.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateNoticeCommand {
    private final Long noticeId;
    private final String title;
    private final String content;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Boolean isActive;
    private final List<String> roleCodes;
}
