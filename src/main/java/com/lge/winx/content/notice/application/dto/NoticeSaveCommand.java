package com.lge.winx.content.notice.application.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NoticeSaveCommand {
    private final Long id;
    private final String title;
    private final String content;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Boolean isActive;
    private final String regId;
    private final LocalDateTime regDtm;
    private final String updId;
    private final LocalDateTime updDtm;

    private final String status;
    private final List<String> targetBusinessIds;
    private final List<String> targetAudiences;
}
