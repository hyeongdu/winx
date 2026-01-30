package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class InitiativeContextDto {
    private Long businessId;
    private String businessName;
    private Long moduleId;
    private String moduleName;
    private Long workstreamId;
    private String workstreamName;
    private Long projectId;
    private String projectName;
    private Long initiativeId;
    private String initiativeName;

    public InitiativeContextDto(Long businessId, String businessName, Long moduleId, String moduleName,
            Long workstreamId, String workstreamName, Long projectId, String projectName,
            Long initiativeId, String initiativeName) {
        this.businessId = businessId;
        this.businessName = businessName;
        this.moduleId = moduleId;
        this.moduleName = moduleName;
        this.workstreamId = workstreamId;
        this.workstreamName = workstreamName;
        this.projectId = projectId;
        this.projectName = projectName;
        this.initiativeId = initiativeId;
        this.initiativeName = initiativeName;
    }
}
