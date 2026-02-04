package com.lge.winx.biz.lookup.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lookup 관리 목록 공통 검색 조건 (옵션).
 * - 키워드: 한글명(name) / 영문명(nameEn) 검색 (일부 엔티티는 name만 적용)
 * - 활성/비활성: isActive 조건 (null이면 전체)
 * 조건 없을 경우 전체 조회, 조건 조합 검색 가능.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManagementListFilter {

    /** 키워드 (한글명/영문명 검색, 옵션). MeasurePeriod는 year 검색에 사용 */
    private String keyword;
    /** 활성 여부 (true=활성, false=비활성, null=전체, 옵션) */
    private Boolean isActive;
}
