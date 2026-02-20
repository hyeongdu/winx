package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Task 수정 이력 항목 응답")
public class TaskHistoryItemResponse {

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "Task No (Tracking ID)")
    private Integer trackingId;

    @Schema(description = "Action Plan")
    private String action;

    @Schema(description = "Issues & Remark")
    private String remarks;

    @Schema(description = "상태 (코드 + 이름)")
    private ComCodeResponse taskStatus;

    @Schema(description = "PLAN 시작일")
    private LocalDate planStartDate;

    @Schema(description = "PLAN 종료일")
    private LocalDate planEndDate;

    @Schema(description = "Act/FC 시작일")
    private LocalDate actFcStartDate;

    @Schema(description = "Act/FC 종료일")
    private LocalDate actFcEndDate;

    @Schema(description = "수정일시")
    private LocalDateTime modifiedAt;

    @Schema(description = "수정자 (user ID)")
    private String modifiedBy;
}
