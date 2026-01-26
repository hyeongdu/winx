package com.lge.winx.old.feature.notice.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class CreateNoticeRequest {
    private String title;
    private String content;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isVisible;
    private Integer viewTo; // 공지 대상 권한 코드 (NULL이면 전체 대상)
}
