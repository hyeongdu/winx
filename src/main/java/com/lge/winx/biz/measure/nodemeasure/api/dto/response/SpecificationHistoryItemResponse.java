package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "구체화 수정 이력 항목")
public class SpecificationHistoryItemResponse {

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "Measure Type 코드")
    private String measureTypeCode;

    @Schema(description = "Period 시작")
    private Integer periodStart;

    @Schema(description = "Period 종료")
    private Integer periodEnd;

    @Schema(description = "Frequency 코드")
    private String measureFrequencyCode;

    @Schema(description = "Customized 코드")
    private String measureCustomizedCode;

    @Schema(description = "Measure 설명")
    private String description;

    @Schema(description = "측정방법")
    private String assumptionOfMeasure;

    @Schema(description = "Module Leader")
    private UserRefResponse moduleLeader;

    @Schema(description = "Module Controller")
    private UserRefResponse moduleController;

    @Schema(hidden = true)
    private Long moduleLeaderId;

    @Schema(hidden = true)
    private Long moduleControllerId;

    @Schema(description = "수정일시")
    private LocalDateTime updatedAt;

    @Schema(description = "수정자")
    private String updatedBy;

    public SpecificationHistoryItemResponse(Integer version,
                                            String measureTypeCode,
                                            Integer periodStart,
                                            Integer periodEnd,
                                            String measureFrequencyCode,
                                            String measureCustomizedCode,
                                            String description,
                                            String assumptionOfMeasure,
                                            Long moduleLeaderId,
                                            Long moduleControllerId,
                                            LocalDateTime updatedAt,
                                            String updatedBy) {
        this.version = version;
        this.measureTypeCode = measureTypeCode;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.measureFrequencyCode = measureFrequencyCode;
        this.measureCustomizedCode = measureCustomizedCode;
        this.description = description;
        this.assumptionOfMeasure = assumptionOfMeasure;
        this.moduleLeaderId = moduleLeaderId;
        this.moduleControllerId = moduleControllerId;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }
}
