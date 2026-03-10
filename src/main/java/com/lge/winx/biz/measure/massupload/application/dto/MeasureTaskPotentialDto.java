package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Measure 1건과 그에 속한 Task/Potential 업로드 행 묶음.
 * <p>MapBuilder 결과 Map의 값 타입. 키는 Measure ID 또는 Mapping code.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasureTaskPotentialDto {

    /** Measure Upload 시트 1행. 수정 행이면 trackingId, 신규 행이면 mappingCode로 식별. */
    private MeasureUploadRowDto measureRow;

    /** 해당 Measure를 참조하는 Task Upload 시트 행 목록 */
    @Builder.Default
    private List<TaskUploadRowDto> taskRows = new ArrayList<>();

    /** 해당 Measure를 참조하는 Potential Upload 시트 행 목록 */
    @Builder.Default
    private List<PotentialUploadRowDto> potentialRows = new ArrayList<>();
}
