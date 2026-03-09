package com.lge.winx.biz.measure.nodemeasure.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Task Plan 수정/추가 건 계획일 연동용 DTO.
 * 수정 건: prev·current 모두 존재. 신규 건: prev=null, current만 존재.
 */
@Getter
@Setter
@NoArgsConstructor
public class TaskPlanDateChangeDto {

    /** 수정 건: 기존 값. 신규 건: null */
    private TaskPlanDateSnapshot prev;
    /** 수정·신규 공통: 현재(요청) 값 */
    private TaskPlanDateSnapshot current;
}
