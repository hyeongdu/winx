package com.lge.winx.biz.measure.measurelog.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.UpdateTaskPlanDateRequest;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Getter;

/**
 * Task 이력 저장을 위한 공통 DTO.
 * Execution(실행 결괏값) 업데이트와 Plan Date(계획일) 업데이트 모두 활용 가능.
 */
@Getter
@Builder
public class SaveTaskHistoryRequest {

    private final String action;
    private final String taskStatusCode;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LocalDate planStartDate;
    private final LocalDate planEndDate;
    private final String remarks;

    // 실행 결과 업데이트용 팩토리
    public static SaveTaskHistoryRequest fromExecutionUpdate(SaveTaskExecutionItemRequest item,
            LocalDate originalPlanStartDate, LocalDate originalPlanEndDate) {
        return SaveTaskHistoryRequest.builder()
                .action(item.getAction())
                .taskStatusCode(item.getTaskStatusCode())
                .startDate(item.getActFcStartDate())
                .endDate(item.getActFcEndDate())
                .planStartDate(originalPlanStartDate) // 기존 값 유지
                .planEndDate(originalPlanEndDate) // 기존 값 유지
                .remarks(item.getRemarks())
                .build();
    }

    // 삭제용 팩토리 (task의 마지막 상태를 그대로 기록)
    public static SaveTaskHistoryRequest fromDeletion(
            com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask task) {
        return SaveTaskHistoryRequest.builder()
                .action(task.getAction())
                .taskStatusCode(task.getTaskStatusCode())
                .startDate(task.getStartDate())
                .endDate(task.getEndDate())
                .planStartDate(task.getPlanStartDate())
                .planEndDate(task.getPlanEndDate())
                .remarks(task.getRemarks())
                .build();
    }

    // 계획일 업데이트용 팩토리 (단건 - UpdateTaskPlanDateRequest)
    public static SaveTaskHistoryRequest fromPlanDateUpdate(UpdateTaskPlanDateRequest request, String originalAction,
            String originalTaskStatusCode, LocalDate originalStartDate, LocalDate originalEndDate,
            String originalRemarks) {
        return SaveTaskHistoryRequest.builder()
                .action(originalAction) // 기존 값 유지
                .taskStatusCode(originalTaskStatusCode) // 기존 값 유지
                .startDate(originalStartDate) // 기존 값 유지
                .endDate(originalEndDate) // 기존 값 유지
                .planStartDate(request.getPlanStartDate())
                .planEndDate(request.getPlanEndDate())
                .remarks(originalRemarks) // 기존 값 유지
                .build();
    }

    // 계획일 업데이트용 팩토리 (리스트 - TaskPlanItemRequest)
    public static SaveTaskHistoryRequest fromPlanDateUpdate(TaskPlanItemRequest item, String originalAction,
            String originalTaskStatusCode, LocalDate originalStartDate, LocalDate originalEndDate,
            String originalRemarks) {
        return SaveTaskHistoryRequest.builder()
                .action(originalAction)
                .taskStatusCode(originalTaskStatusCode)
                .startDate(originalStartDate)
                .endDate(originalEndDate)
                .planStartDate(item.getStartDate())
                .planEndDate(item.getEndDate())
                .remarks(originalRemarks)
                .build();
    }
}
