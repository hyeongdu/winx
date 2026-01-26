package com.lge.winx.old.feature.measure.list.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeasureListDto {
    private Long id;
    private String measureId;
    private String name;
    private String description;
    private String creatorId;
    private String creatorName;
    private Integer gateLevel;
    private String levelupActionName; // Levelup Action 이름 (common_measure_status.levelup_action_name)
    private Long moduleId;
    private String moduleName;
    private Long workstreamId;
    private String workstreamName;
    private Long projectId;
    private String projectName;
    private Long initiativeId;
    private String initiativeName;
    private Integer measureTypeId;
    private String measureTypeName;
    private String measureOwner;
    private String moduleLeaderId;
    private String moduleLeaderName;
    private String controller;
    private String boardCoach;
    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
    private String hierarchyPath;
    private Integer folderDepth;
}
