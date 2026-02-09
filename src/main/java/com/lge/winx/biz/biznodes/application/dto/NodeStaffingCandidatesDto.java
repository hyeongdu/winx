package com.lge.winx.biz.biznodes.application.dto;

import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class NodeStaffingCandidatesDto {
    private List<StaffingUserDto> pmo;
    private List<StaffingUserDto> moduleLeader;
    private List<StaffingUserDto> moduleController;
    private List<StaffingUserDto> boardCoach;
    private List<StaffingUserDto> measureOwner;
}
