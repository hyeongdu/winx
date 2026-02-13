package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Builder
@Schema(description = "Measure 상세 응답 (등록/구체화/실행/수익화)")
public class NodeMeasureDetailResponse {

    @Schema(description = "Measure ID", example = "1001")
    private Long id;

    @Schema(description = "Tracking ID", example = "TRK-2025-0001")
    private String trackingId;

    @Schema(description = "승인 상태 정보")
    private MeasureApprovalStatusResponse approvalStatus;

    @Schema(description = "DROP 승인 요청 상태 (요청 중이면 해당 건, 없으면 최근 요청 건)")
    private DropApprovalStatusResponse dropApprovalStatus;

    /** 패키지 내부 전용 DTO (섹션 타입은 외부에서 직접 사용하지 않음). */
    @Schema(description = "등록 섹션")
    private RegistrationSectionResponse registration;
}
