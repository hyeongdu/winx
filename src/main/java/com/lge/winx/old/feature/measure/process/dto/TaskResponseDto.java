package com.lge.winx.old.feature.measure.process.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskResponseDto {
    private Long id;
    private String taskId;
    private String taskName;
    private String description;
    private Integer statusId;
    private String statusName;
    private String planStartDate;
    private String planEndDate;
}

