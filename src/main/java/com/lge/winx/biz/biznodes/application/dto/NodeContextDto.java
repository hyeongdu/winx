package com.lge.winx.biz.biznodes.application.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodeContextDto {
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
    private Long pmoId;
    private Long moduleLeaderId;
    private Long moduleControllerId;
    private Long boardCoachId;
    private Long measureOwnerId;
    private Boolean isAuthInheritanceDetached;

    public List<Long> getStaffingUserIds() {
        List<Long> ids = new ArrayList<>();
        addIfNotNull(ids, pmoId);
        addIfNotNull(ids, moduleLeaderId);
        addIfNotNull(ids, moduleControllerId);
        addIfNotNull(ids, boardCoachId);
        addIfNotNull(ids, measureOwnerId);
        return ids;
    }

    private void addIfNotNull(List<Long> ids, Long value) {
        if (value != null) {
            ids.add(value);
        }
    }
}
