package com.lge.winx.content.notice.application.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NoticeSearchCondition {
    private final String title;
    private final Boolean isActive;
}
