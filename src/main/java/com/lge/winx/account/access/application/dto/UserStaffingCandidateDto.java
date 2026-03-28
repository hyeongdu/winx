package com.lge.winx.account.access.application.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserStaffingCandidateDto {

    private Long userId;
    private String userName;
    private String email;
    private String departmentCode;
    private String departmentName;
    private String positionCode;
    private String positionName;
    private String roleCode;
    private String roleName;
}
