package com.lge.winx.biz.measure.task.application.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TaskPlanSaveCommand {

    private Long taskPlanId;
    private String name;
    private String taskStatusCode;
    private LocalDate startDate;
    private LocalDate endDate;
    private String comment;
    private Integer trackingId;
}
