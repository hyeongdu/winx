package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Submission Monitoring 엑셀 다운로드용 목록 조회 응답")
public class SubmissionMonitoringSubmissionExcelResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "조회 스코프")
    private Scope scope;

    @Schema(description = "전체 건수")
    private Long totalElements;

    @Schema(description = "목록 데이터(페이징 없음)")
    private List<SubmissionMonitoringSubmissionPageResponse.Item> items = new ArrayList<>();

    public static SubmissionMonitoringSubmissionExcelResponse of(
            OffsetDateTime asOf,
            Scope scope,
            Long totalElements,
            List<SubmissionMonitoringSubmissionPageResponse.Item> items) {
        SubmissionMonitoringSubmissionExcelResponse response = new SubmissionMonitoringSubmissionExcelResponse();
        response.setAsOf(asOf);
        response.setScope(scope);
        response.setTotalElements(totalElements);
        response.setItems(items == null ? new ArrayList<>() : items);
        return response;
    }

    @Getter
    @Setter
    @Schema(description = "조회 스코프 정보")
    public static class Scope {
        @Schema(description = "사업 ID")
        private Long businessId;
        @Schema(description = "기준 연도")
        private Integer year;
        @Schema(description = "기준 월")
        private Integer month;
        @Schema(description = "제출 상태 필터")
        private SubmissionStatus submissionStatus;
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "워크스트림 ID")
        private Long workstreamId;
        @Schema(description = "프로젝트 ID")
        private Long projectId;
        @Schema(description = "이니셔티브 ID")
        private Long initiativeId;
        @Schema(description = "node_measure.id")
        private Long measureId;
        @Schema(description = "키워드")
        private String keyword;
        @Schema(description = "메일 독촉 발송 가능 여부")
        private boolean mailReminderAvailable;

        public static Scope of(
                Long businessId,
                Integer year,
                Integer month,
                SubmissionStatus submissionStatus,
                Long moduleId,
                Long workstreamId,
                Long projectId,
                Long initiativeId,
                Long measureId,
                String keyword,
                boolean mailReminderAvailable) {
            Scope scope = new Scope();
            scope.setBusinessId(businessId);
            scope.setYear(year);
            scope.setMonth(month);
            scope.setSubmissionStatus(submissionStatus);
            scope.setModuleId(moduleId);
            scope.setWorkstreamId(workstreamId);
            scope.setProjectId(projectId);
            scope.setInitiativeId(initiativeId);
            scope.setMeasureId(measureId);
            scope.setKeyword(keyword);
            scope.setMailReminderAvailable(mailReminderAvailable);
            return scope;
        }
    }
}
