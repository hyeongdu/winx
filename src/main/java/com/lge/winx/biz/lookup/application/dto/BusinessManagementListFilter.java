package com.lge.winx.biz.lookup.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Lookup 사업별 관리 목록 검색 조건.
 * - nodeBusinessId: 필수 (사업 ID)
 * - 키워드: 한글명(name) / 영문명(nameEn) 검색 (일부 엔티티는 name만 적용)
 * - 활성/비활성: isActive 조건 (null이면 전체)
 * 조건 없을 경우 전체 조회, 조건 조합 검색 가능.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessManagementListFilter {

    /** 사업 ID (필수) */
    private Long nodeBusinessId;
    /** 키워드 (한글명/영문명 검색, 옵션) */
    private String keyword;
    /** 부모 Account 코드 (사업별 Measure Account 조회 시 옵션) */
    private String parentCode;
    /** 자식 Account 코드 (사업별 Measure Account 조회 시 옵션) */
    private String childCode;
    /** 활성 여부 (true=활성, false=비활성, null=전체, 옵션) */
    private Boolean isActive;
}
