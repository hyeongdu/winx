package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/** Task Upload 시트의 데이터 1행. rowNumber 1-based, cells는 컬럼명→셀 값. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskUploadRowDto {

    private int rowNumber;
    private Map<String, String> cells;
}
