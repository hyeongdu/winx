package com.lge.winx.old.feature.measure.process.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class DeleteTasksRequest {
    private List<Long> taskIds;
}

