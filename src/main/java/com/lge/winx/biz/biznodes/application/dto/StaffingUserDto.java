package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StaffingUserDto {
    private Long id;
    private String name;
    private String email;
    private String departmentCode;
    private String departmentName;
    private String positionName;
    private String roleCode;
    private String roleName;
    private Boolean eligible;

    private StaffingUserDto(Long id, String name, String email,
            String departmentCode, String departmentName, String positionName,
            String roleCode, String roleName, Boolean eligible) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.positionName = positionName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.eligible = eligible;
    }

    public static StaffingUserDto of(Long id, String name, String email,
            String departmentCode, String departmentName, String positionName,
            String roleCode, String roleName, Boolean eligible) {
        return new StaffingUserDto(
                id, name, email, departmentCode, departmentName, positionName, roleCode, roleName, eligible);
    }
}
