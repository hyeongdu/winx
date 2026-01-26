package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateNodeRequest {
    private String nodeType; // "folder", "module", "workstream", "project", "initiative", "measure"
    private String name;
    private String description;
    private Long parentId; // 부모 노드 ID
    private String parentType; // 부모 노드 타입
    private String creatorId; // 생성자 ID (Measure 생성 시 필요)
    private String moduleLeaderId; // Module Leader ID (Module 생성 시 필요)
    private String pmoId; // PMO ID (최상위 폴더 생성 시 필요)
    private String controllerId; // Controller ID (Measure 생성 시 필요)
    private String boardCoachId; // Board Coach ID (Measure 생성 시 필요)
    private String measureOwnerId; // Measure Owner ID (Measure 생성 시 필요)
}
