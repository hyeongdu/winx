package com.lge.winx.account.access.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class UserBusinessRoleDto {

    private Long businessId;
    private String roleCode;

    public UserBusinessRoleDto(Long businessId, String roleCode) {
        this.businessId = businessId;
        this.roleCode = roleCode;
    }
}
