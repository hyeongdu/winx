package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NodePathContextDto {
    private Long businessId;
    private String businessName;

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

    private Long measureId;
    private String measureName;
}
