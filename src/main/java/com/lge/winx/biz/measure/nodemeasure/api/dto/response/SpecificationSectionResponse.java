package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
/**
 * 패키지 내부 전용 DTO (외부에서 직접 사용하지 않음).
 */
@Schema(description = "구체화 섹션 DTO")
public class SpecificationSectionResponse {

    @Schema(description = "Measure ID", example = "1001")
    private Long id;

    @Schema(description = "Tracking ID", example = "TRK-2025-0001")
    private String trackingId;

    @Schema(description = "Module Leader 정보")
    private UserRefResponse moduleLeader;

    @Schema(description = "Measure Frequency 코드")
    private ComCodeResponse measureFrequency;

    @Schema(description = "Measure Customized 코드")
    private ComCodeResponse measureCustomized;

    @Schema(description = "Measure 설명")
    private String description;

    @Schema(description = "Module Controller 정보")
    private UserRefResponse moduleController;

    @Schema(description = "Measure Account 코드")
    private ComCodeResponse measureAccount;

    @Schema(description = "측정방법")
    private String assumptionOfMeasure;

    @Schema(description = "Task 목록")
    private List<SpecificationTaskResponse> tasks;

    @Schema(description = "Financial Effect 목록")
    private List<SpecificationFinancialEffectResponse> financialEffects;

    @Schema(description = "승인 내역 목록")
    private List<ApprovalHistoryDto> approvalHistories;

    @Schema(description = "Currency 코드 (KRW, USD, EUR). 미입력 시 기존값 유지")
    private String currency;
}
