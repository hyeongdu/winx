package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Submission Monitoring 제출 독촉 메일 일괄 발송 요청")
public class SubmissionMonitoringMailReminderRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @NotEmpty
    @Size(max = 100)
    @ArraySchema(
            schema = @Schema(description = "발송 대상 node_measure.id", example = "101"),
            arraySchema = @Schema(
                    description = "발송 대상 Measure ID 목록. 서버에서 중복 제거 후 처리하며 최대 100개까지 허용합니다.",
                    requiredMode = Schema.RequiredMode.REQUIRED))
    private List<@NotNull Long> nodeMeasureIds;

    @NotBlank
    @Schema(
            description = "메일 제목. blank 불가이며 서버에서 trim 후 사용합니다.",
            example = "[WinX] Submission Monitoring 제출 독촉 안내",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String subject;

    @NotBlank
    @Schema(
            description = "메일 본문. blank 불가이며 서버에서 trim 후 사용합니다.",
            example = "미제출 Measure에 대해 월 마감 전 제출을 요청드립니다.",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;
}
