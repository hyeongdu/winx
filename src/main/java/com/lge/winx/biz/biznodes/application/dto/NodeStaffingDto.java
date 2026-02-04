package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NodeStaffingDto {
    private StaffingUserDto pmo;
    private StaffingUserDto moduleLeader;
    private StaffingUserDto moduleController;
    private StaffingUserDto boardCoach;
    private StaffingUserDto measureOwner;
}
