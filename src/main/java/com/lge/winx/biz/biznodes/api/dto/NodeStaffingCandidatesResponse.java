package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "담당자 후보 목록")
public class NodeStaffingCandidatesResponse {
    @Schema(description = "PMO 후보")
    private List<StaffingUserResponse> pmo;
    @Schema(description = "Module Leader 후보")
    private List<StaffingUserResponse> moduleLeader;
    @Schema(description = "Module Controller 후보")
    private List<StaffingUserResponse> moduleController;
    @Schema(description = "Board Coach 후보")
    private List<StaffingUserResponse> boardCoach;
    @Schema(description = "Measure Owner 후보 (measure만)")
    private List<StaffingUserResponse> measureOwner;
}
