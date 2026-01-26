package com.lge.winx.old.feature.measure.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeasureDetailDto {

    private Long id;
    private String measureId;
    private String name;
    private String description;

    // Creator 정보
    private String creatorId;
    private String creatorName;

    // Gate Level 정보
    private Integer gateLevel;
    private String levelupActionName; // Levelup Action 이름 (common_measure_status.levelup_action_name)

    // 부모 노드 정보
    private Long rootFolderId;
    private Long folderId;
    private String folderName;
    private Long moduleId;
    private String moduleName;
    private Long workstreamId;
    private String workstreamName;
    private Long projectId;
    private String projectName;
    private Long initiativeId;
    private String initiativeName;

    // Measure 상세 정보
    private Integer measureTypeId;
    private String measureTypeName;
    private String implementationRisk;
    private String moduleLeader;

    private Integer legalEntityId;
    private String legalEntityName;
    private Integer costCenterId;
    private String costCenterName;
    private Integer ohAccountId;
    private String ohAccountName;

    private String measureOwner;
    private String boardCoach;
    private String pmo;
    private String controller;
    private String moduleLeaderId;
    private String moduleLeaderName;
    private String incrementalMeasure;

    private String frequency;
    private String includedInFinancialPlanning;
    private String documentationOfAssumptions;

    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;

    private String hierarchyPath;
    private Integer folderDepth;
}
