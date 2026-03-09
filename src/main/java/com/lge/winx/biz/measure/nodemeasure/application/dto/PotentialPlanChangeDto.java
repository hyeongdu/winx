package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Potential Plan 수정/추가 건 연동용 DTO.
 * 수정 건: prev·current 모두 존재(accountCode/accountName 변경 시). 신규 건: prev=null, current만 존재(detailList 포함).
 */
@Getter
@Setter
@NoArgsConstructor
public class PotentialPlanChangeDto {

    /** 수정 건: 기존 값(detailList 없음). 신규 건: null */
    private PotentialPlanChangeSnapshot prev;
    /** 수정·신규 공통: 현재(요청) 값. 신규/수정 모두 detailList 포함 */
    private PotentialPlanChangeSnapshot current;
}
