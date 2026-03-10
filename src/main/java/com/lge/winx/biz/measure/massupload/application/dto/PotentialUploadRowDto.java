package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/** Potential Upload 시트의 데이터 1행. rowNumber 1-based. No 컬럼 = Potential tracking_id (스펙 5.3). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PotentialUploadRowDto {

    private int rowNumber;
    private Map<String, String> cells;
}
