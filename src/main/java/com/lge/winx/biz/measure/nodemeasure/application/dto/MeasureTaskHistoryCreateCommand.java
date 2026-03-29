package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

/**
 * MeasureTaskHistory 엔티티 생성을 위한 Command DTO.
 * TaskExecutionSaveService → MeasureTaskHistoryMapper 간 전달 객체.
 *
 * <p>컬럼별 is_changed_* 와 별개로, master {@code isChanged}는 추적 필드(action·상태·일자·diff_end_day·remarks 등)
 * 중 하나라도 바뀌면 true이다.</p>
 */
@Getter
@Builder
public class MeasureTaskHistoryCreateCommand {

    private final Long measureTaskId;
    private final Long nodeMeasureId;
    private final int version;
    private final Integer trackingId;

    // 현재 값 (변경 후)
    private final String action;
    private final String taskStatusCode;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LocalDate planStartDate;
    private final LocalDate planEndDate;
    private final Integer diffEndDay;
    private final String remarks;

    // 변경 여부 플래그
    private final boolean isChanged;
    private final boolean isChangedAction;
    private final boolean isChangedTaskStatusCode;
    private final boolean isChangedStartDate;
    private final boolean isChangedEndDate;
    private final boolean isChangedDiffEndDay;
    private final boolean isChangedRemarks;
    private final boolean isChangedPlanStartDate;
    private final boolean isChangedPlanEndDate;

    // 감사 정보
    private final String regId;
    private final LocalDateTime regDtm;

    /**
     * 정적 팩토리 — task 원본 값과 SaveTaskHistoryRequest를 비교하여 isChanged 플래그를 자동 계산.
     * task 업데이트 이전에 호출해야 isChanged 값이 정확함.
     */
    public static MeasureTaskHistoryCreateCommand of(
            MeasureTask originalTask,
            com.lge.winx.biz.measure.measurelog.application.dto.SaveTaskHistoryRequest request,
            int version,
            Integer diffEndDay,
            String regId,
            LocalDateTime regDtm) {
        boolean changedAction = !Objects.equals(originalTask.getAction(), request.getAction());
        boolean changedTaskStatusCode = !Objects.equals(originalTask.getTaskStatusCode(), request.getTaskStatusCode());
        boolean changedStartDate = !Objects.equals(originalTask.getStartDate(), request.getStartDate());
        boolean changedEndDate = !Objects.equals(originalTask.getEndDate(), request.getEndDate());
        boolean changedDiffEndDay = !Objects.equals(originalTask.getDiffEndDay(),
                (diffEndDay != null ? diffEndDay : originalTask.getDiffEndDay()));
        boolean changedRemarks = !Objects.equals(originalTask.getRemarks(), request.getRemarks());
        boolean changedPlanStartDate = !Objects.equals(originalTask.getPlanStartDate(), request.getPlanStartDate());
        boolean changedPlanEndDate = !Objects.equals(originalTask.getPlanEndDate(), request.getPlanEndDate());

        boolean masterChanged = changedAction || changedTaskStatusCode || changedStartDate || changedEndDate
                || changedDiffEndDay || changedRemarks || changedPlanStartDate || changedPlanEndDate;

        return MeasureTaskHistoryCreateCommand.builder()
                .measureTaskId(originalTask.getId())
                .nodeMeasureId(originalTask.getNodeMeasureId())
                .version(version)
                .trackingId(originalTask.getTrackingId())
                .action(request.getAction())
                .taskStatusCode(request.getTaskStatusCode())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .planStartDate(request.getPlanStartDate())
                .planEndDate(request.getPlanEndDate())
                .diffEndDay(diffEndDay != null ? diffEndDay : originalTask.getDiffEndDay()) // PlanDate 업데이트 시엔 기존 값 유지할
                                                                                            // 수 있게
                .remarks(request.getRemarks())
                .isChanged(masterChanged)
                .isChangedAction(changedAction)
                .isChangedTaskStatusCode(changedTaskStatusCode)
                .isChangedStartDate(changedStartDate)
                .isChangedEndDate(changedEndDate)
                .isChangedDiffEndDay(changedDiffEndDay)
                .isChangedRemarks(changedRemarks)
                .isChangedPlanStartDate(changedPlanStartDate)
                .isChangedPlanEndDate(changedPlanEndDate)
                .regId(regId)
                .regDtm(regDtm)
                .build();
    }
}
