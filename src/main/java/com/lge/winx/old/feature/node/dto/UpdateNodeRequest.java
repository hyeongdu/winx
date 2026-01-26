package com.lge.winx.old.feature.node.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateNodeRequest {
    private Long nodeId;
    private String nodeType;
    private String name;
    private String description;
    private String moduleLeaderId;
    private String pmoId;
    private String controllerId;
    private String boardCoachId;
}

