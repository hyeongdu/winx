package com.lge.winx.old.feature.measure.process.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskRequestDto {
    private String taskId;
    private String taskName;
    private String description;
    private Integer statusId;
    private String planStartDate;
    private String planEndDate;
}

