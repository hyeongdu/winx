package com.lge.winx.content.notice.application.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NoticeSearchCondition {
    private final String title;
    private final Boolean isActive;
    private final boolean filterByDate;  // true: startDate <= 오늘 <= endDate 적용

    // getNoticesLegacy 검색 조건
    private final Long businessId;
    private final String keyword;       // title / content LIKE 검색
    private final List<String> regIds;  // 작성자 ID 목록 (keyword로 조회된 유저)
}
