package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserStaffingDto {
    private Long userId;
    private String userName;
    private String email;
    private String departmentCode;
    private String positionCode;
    private String roleCode;
    private String roleName;

    public UserStaffingDto(Long userId, String userName, String email, String departmentCode,
            String positionCode, String roleCode, String roleName) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.departmentCode = departmentCode;
        this.positionCode = positionCode;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }
}
