package com.lge.winx.biz.lookup.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure Account 관리 목록 전용 검색 조건 (모두 선택 사항).
 * - 키워드: 영문명(nameEn) / 한글명(name) 검색
 * - 부모 Account 선택: 해당 부모의 직계 자식만 조회 (parent_code = parentCode)
 * - 자식 Account 선택: 해당 자식 계정만 조회 (code = childCode)
 * - 활성/비활성 여부
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeasureAccountListFilter {

    /** 키워드 (한글명/영문명 검색, 옵션) */
    private String keyword;
    /** 부모 Account 코드 (선택 시 해당 부모의 직계 자식만 조회, 옵션) */
    private String parentCode;
    /** 자식 Account 코드 (선택 시 해당 계정만 조회, 옵션) */
    private String childCode;
    /** 활성 여부 (true/false, null=전체, 옵션) */
    private Boolean isActive;
}
