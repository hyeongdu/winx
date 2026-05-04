package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure 보안 열람(reader) 사용자 목록")
public class MeasureSecurityReadersResponse {

    @Schema(description = "열람 허용 사용자 (부서·법인·직급)")
    private List<MeasureSecurityReaderUserResponse> readers;
}
