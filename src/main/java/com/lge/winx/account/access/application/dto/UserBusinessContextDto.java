package com.lge.winx.account.access.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class UserBusinessContextDto {
    private Long userId;
    private String userName;
    private Long businessId;
    private String businessName;
    private String roleCode;
    private String roleName;
    private String departmentCode;
    private String departmentName;

    public UserBusinessContextDto(Long userId, String userName, Long businessId, String businessName,
            String roleCode, String roleName, String departmentCode, String departmentName) {
        this.userId = userId;
        this.userName = userName;
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
    }
}
