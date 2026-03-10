package com.lge.winx.biz.measure.massupload.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** 스펙 6.3 notApplied. 검증 실패로 DB 미반영 건 수와 상세 목록(에러 코드·메시지 등) */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "미적용(검증 실패) 건 목록")
public class MassUploadNotAppliedDto {

    @Schema(description = "미적용 건수")
    private int count;

    @Schema(description = "미적용 건 상세")
    private List<MassUploadNotAppliedItemDto> items;
}
