package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "실행 섹션 저장 요청")
public class SaveNodeMeasureIl2Request {
    // TODO: execution 섹션 저장 필드 추가

    private Long businessId;
}