package com.lge.winx.biz.measure.approval.persistence.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 조회 조건: measureId, measureLevelCode.
 * 해당 measure의 해당 레벨에 대한 승인일 조회 시 사용.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MeasureLevelDto {

    private Long measureId;
    private String measureLevelCode;
}
