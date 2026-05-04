package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 현재 사용자 기준 Measure 보안 플래그 및 콘텐츠 열람 가능 여부(보안 메저일 때 Staffing·Reader 여부). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure 보안·열람 가능 여부 (현재 로그인 사용자 기준)")
public class MeasureSecurityAccessResponse {

    @Schema(description = "보안 Measure 여부 (node_measure.is_secure), JSON 키는 isSecure")
    @JsonProperty("isSecure")
    private boolean isSecure;

    @Schema(
            description =
                    "현재 사용자가 Measure 데이터(콘텐츠)를 열람할 수 있는지. 비보안이면 true. 보안이면 해당 사업에서 PMO/Admin 역할이거나, "
                            + "Measure Staffing(Owner·PMO·Module Leader·Module Controller·Board Coach)이거나 measure_security_user reader 인 경우 true")
    private boolean viewerHasReadPermission;
}
