package com.lge.winx.old.feature.notice.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class NoticeDto {
    private Long id;
    private String title;
    private String content;
    private String authorId;
    private String authorName;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isVisible;
    private Integer viewTo; // 공지 대상 권한 코드 (NULL이면 전체 대상)
    private String viewToName; // 공지 대상 권한 이름
    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
}
