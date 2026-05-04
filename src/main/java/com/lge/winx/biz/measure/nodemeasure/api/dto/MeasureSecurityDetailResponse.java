package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.biz.biznodes.api.dto.NodeStaffingResponse;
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
@Schema(description = "Measure 보안 상세 (Staffing + Readers)")
public class MeasureSecurityDetailResponse {

    @Schema(description = "현재 담당자")
    private NodeStaffingResponse staffing;

    @Schema(description = "열람 허용 사용자")
    private List<MeasureSecurityReaderUserResponse> readers;
}
