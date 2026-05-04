package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.biz.biznodes.api.dto.NodeStaffingResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure 보안 설정용 Staffing 스냅샷")
public class MeasureSecurityStaffingResponse {

    @Schema(description = "현재 담당자 (PMO·Leader·Controller·Coach·Measure Owner)")
    private NodeStaffingResponse staffing;
}
