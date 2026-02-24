package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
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
 * isChanged* 플래그는 task 업데이트 이전 원본 값과 요청 값을 비교하여 계산.
 */
@Getter
@Builder
public class MeasureTaskHistoryCreateCommand {

    private final Long measureTaskId;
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

    // 변경 구분 코드 (선택 — 초기 등록 등 특수 케이스에서 사용)
    private final String taskChangeTypeCode;

    // 변경 여부 플래그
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
     * 정적 팩토리 — task 원본 값과 요청 값을 비교하여 isChanged 플래그를 자동 계산.
     * task 업데이트 이전에 호출해야 isChanged 값이 정확함.
     */
    public static MeasureTaskHistoryCreateCommand of(
            MeasureTask originalTask,
            SaveTaskExecutionItemRequest item,
            int version,
            Integer diffEndDay,
            String taskChangeTypeCode,
            String regId,
            LocalDateTime regDtm) {
        return MeasureTaskHistoryCreateCommand.builder()
                .measureTaskId(originalTask.getId())
                .version(version)
                .trackingId(originalTask.getTrackingId())
                .action(item.getAction())
                .taskStatusCode(item.getTaskStatusCode())
                .startDate(item.getActFcStartDate())
                .endDate(item.getActFcEndDate())
                .planStartDate(originalTask.getPlanStartDate())
                .planEndDate(originalTask.getPlanEndDate())
                .diffEndDay(diffEndDay)
                .remarks(item.getRemarks())
                .taskChangeTypeCode(taskChangeTypeCode)
                .isChangedAction(!Objects.equals(originalTask.getAction(), item.getAction()))
                .isChangedTaskStatusCode(!Objects.equals(originalTask.getTaskStatusCode(), item.getTaskStatusCode()))
                .isChangedStartDate(!Objects.equals(originalTask.getStartDate(), item.getActFcStartDate()))
                .isChangedEndDate(!Objects.equals(originalTask.getEndDate(), item.getActFcEndDate()))
                .isChangedDiffEndDay(!Objects.equals(originalTask.getDiffEndDay(), diffEndDay))
                .isChangedRemarks(!Objects.equals(originalTask.getRemarks(), item.getRemarks()))
                .isChangedPlanStartDate(false) // 실행 API에서는 수정하지 않으므로 변경점 없음
                .isChangedPlanEndDate(false) // 실행 API에서는 수정하지 않으므로 변경점 없음
                .regId(regId)
                .regDtm(regDtm)
                .build();
    }
}
