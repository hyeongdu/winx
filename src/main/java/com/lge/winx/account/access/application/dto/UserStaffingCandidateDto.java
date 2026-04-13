package com.lge.winx.account.access.application.dto;

import lombok.Getter;

@Getter
public class UserStaffingCandidateDto {

    private Long userId;
    private String userName;
    private String email;
    private String departmentCode;
    private String departmentName;
    private String legalEntityCode;
    private String legalEntityName;
    private String positionCode;
    private String positionName;
    private String roleCode;
    private String roleName;

    public UserStaffingCandidateDto(Long userId, String userName, String email, String departmentCode,
            String departmentName, String legalEntityCode, String legalEntityName, String positionCode,
            String positionName, String roleCode, String roleName) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.legalEntityCode = legalEntityCode;
        this.legalEntityName = legalEntityName;
        this.positionCode = positionCode;
        this.positionName = positionName;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }
}
