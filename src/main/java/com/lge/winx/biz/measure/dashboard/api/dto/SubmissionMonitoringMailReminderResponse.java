package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Submission Monitoring 제출 독촉 메일 일괄 발송 응답")
public class SubmissionMonitoringMailReminderResponse {

    @Schema(description = "중복 제거 후 요청으로 처리된 Measure 개수", example = "3")
    private Integer requestedMeasureCount;

    @Schema(description = "발송 가능 대상 Measure 개수", example = "2")
    private Integer eligibleMeasureCount;

    @Schema(description = "실제 발송 처리된 메일 개수", example = "2")
    private Integer sentMailCount;

    @Schema(description = "제외된 Measure 개수", example = "1")
    private Integer excludedMeasureCount;

    @Schema(description = "제외된 Measure 목록")
    private List<ExcludedMeasure> excludedMeasures = new ArrayList<>();

    public static SubmissionMonitoringMailReminderResponse of(
            int requestedMeasureCount,
            int eligibleMeasureCount,
            int sentMailCount,
            List<ExcludedMeasure> excludedMeasures) {
        SubmissionMonitoringMailReminderResponse response = new SubmissionMonitoringMailReminderResponse();
        response.setRequestedMeasureCount(requestedMeasureCount);
        response.setEligibleMeasureCount(eligibleMeasureCount);
        response.setSentMailCount(sentMailCount);
        response.setExcludedMeasures(excludedMeasures == null ? new ArrayList<>() : excludedMeasures);
        response.setExcludedMeasureCount(response.getExcludedMeasures().size());
        return response;
    }

    @Getter
    @Setter
    @Schema(description = "제외된 Measure 정보")
    public static class ExcludedMeasure {

        @Schema(description = "node_measure.id", example = "70")
        private Long nodeMeasureId;

        @Schema(description = "Measure ID(tracking_id)", example = "M00070")
        private String trackingId;

        @Schema(
                description = "제외 사유 코드",
                example = "SUBMITTED_ALREADY",
                allowableValues = {
                        "SUBMITTED_ALREADY",
                        "MEASURE_NOT_FOUND",
                        "MEASURE_INACTIVE",
                        "OWNER_NOT_FOUND",
                        "OWNER_USER_NOT_FOUND",
                        "OWNER_USER_INACTIVE",
                        "OWNER_EMAIL_NOT_FOUND",
                        "MAIL_SEND_FAILED"
                })
        private String reasonCode;

        @Schema(description = "제외 사유 메시지", example = "이미 제출 완료된 Measure 입니다.")
        private String reasonMessage;

        public static ExcludedMeasure of(
                Long nodeMeasureId,
                String trackingId,
                String reasonCode,
                String reasonMessage) {
            ExcludedMeasure item = new ExcludedMeasure();
            item.setNodeMeasureId(nodeMeasureId);
            item.setTrackingId(trackingId);
            item.setReasonCode(reasonCode);
            item.setReasonMessage(reasonMessage);
            return item;
        }
    }
}
