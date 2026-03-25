package com.lge.winx.account.access.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserBusinessAccessContextDto {

    private Long businessId;
    private String businessName;
    private String roleCode;
    private String roleName;

    public UserBusinessAccessContextDto(Long businessId, String businessName, String roleCode, String roleName) {
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }
}
