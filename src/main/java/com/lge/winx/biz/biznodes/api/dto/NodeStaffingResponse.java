package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "노드 담당자")
public class NodeStaffingResponse {
    @Schema(description = "PMO")
    private StaffingUserResponse pmo;
    @Schema(description = "Module Leader")
    private StaffingUserResponse moduleLeader;
    @Schema(description = "Module Controller")
    private StaffingUserResponse moduleController;
    @Schema(description = "Board Coach")
    private StaffingUserResponse boardCoach;
    @Schema(description = "Measure Owner (measure만)")
    private StaffingUserResponse measureOwner;
}
