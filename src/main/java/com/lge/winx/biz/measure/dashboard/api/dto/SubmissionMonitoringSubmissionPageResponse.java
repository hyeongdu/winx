package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Submission Monitoring 목록 조회 응답")
public class SubmissionMonitoringSubmissionPageResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "조회 스코프")
    private Scope scope;

    @Schema(description = "메일 독촉 발송 가능 여부")
    private boolean mailReminderAvailable;

    @Schema(description = "페이지 정보")
    private Page page;

    @Schema(description = "목록 데이터")
    private List<Item> items = new ArrayList<>();

    public static SubmissionMonitoringSubmissionPageResponse of(
            OffsetDateTime asOf,
            Scope scope,
            boolean mailReminderAvailable,
            Page page,
            List<Item> items) {
        SubmissionMonitoringSubmissionPageResponse response = new SubmissionMonitoringSubmissionPageResponse();
        response.setAsOf(asOf);
        response.setScope(scope);
        response.setMailReminderAvailable(mailReminderAvailable);
        response.setPage(page);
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
                String keyword) {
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
            return scope;
        }
    }

    @Getter
    @Setter
    @Schema(description = "페이지 메타")
    public static class Page {
        @Schema(description = "현재 페이지 번호(0-base)")
        private Integer page;
        @Schema(description = "페이지 크기")
        private Integer size;
        @Schema(description = "전체 건수")
        private Long totalElements;
        @Schema(description = "전체 페이지 수")
        private Integer totalPages;

        public static Page of(
                Integer page,
                Integer size,
                Long totalElements,
                Integer totalPages) {
            Page pageDto = new Page();
            pageDto.setPage(page);
            pageDto.setSize(size);
            pageDto.setTotalElements(totalElements);
            pageDto.setTotalPages(totalPages);
            return pageDto;
        }
    }

    @Getter
    @Setter
    @Schema(description = "행 데이터")
    public static class Item {
        @Schema(description = "node_measure.id")
        private Long nodeMeasureId;
        @Schema(description = "Measure ID(tracking_id)")
        private String trackingId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "워크스트림명")
        private String workstreamName;
        @Schema(description = "Measure명")
        private String measureName;
        @Schema(description = "부서명")
        private String departmentName;
        @Schema(description = "Measure Owner명")
        private String measureOwnerName;
        @Schema(description = "Measure Owner 직책명")
        private String measureOwnerPositionName;
        @Schema(description = "현재 IL (예: IL2)")
        private String currentIl;
        @Schema(description = "IL 승인일시")
        private LocalDateTime ilApprovedDate;
        @Schema(description = "제출 정보")
        private Submission submission;
        @Schema(description = "업데이트 상태")
        private UpdateStatus updateStatus;
        @Schema(description = "승인 진행중 여부")
        private boolean isApprovalInProgress;
        @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
        private Boolean isSecure;
    }

    @Getter
    @Setter
    @Schema(description = "제출 정보")
    public static class Submission {
        @Schema(description = "제출 상태")
        private Status status;
        @Schema(description = "제출일시")
        private LocalDateTime submissionDate;
    }

    @Getter
    @Setter
    @Schema(description = "제출 상태 코드/라벨")
    public static class Status {
        @Schema(description = "상태 코드 (SUBMITTED|NOT_SUBMITTED)")
        private String code;
        @Schema(description = "상태 라벨")
        private String label;
    }

    @Getter
    @Setter
    @Schema(description = "업데이트 상태")
    public static class UpdateStatus {
        @Schema(description = "Task 변경 여부(Y/N)")
        private String taskUpdatedYn;
        @Schema(description = "Potential 변경 여부(Y/N)")
        private String potentialUpdatedYn;
        @Schema(description = "최신 업데이트 일시")
        private LocalDateTime lastUpdateDate;
        @Schema(description = "이번 달 제출 comment")
        private String comment;
    }
}
