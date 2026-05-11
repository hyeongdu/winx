package com.lge.winx.account.access.application.dto;

import java.time.LocalDateTime;
import lombok.Getter;

@Getter
public class UserAuthorityListItemDto {

    private final Long userId;
    private final String userName;
    private final String email;
    private final String secondaryEmail;
    private final String legalEntityName;
    private final String departmentName;
    private final String positionName;
    private final Long businessId;
    private final String businessName;
    private final String roleCode;
    private final String roleName;
    private final String remarks;
    private final LocalDateTime regDtm;

    public UserAuthorityListItemDto(
            Long userId,
            String userName,
            String email,
            String secondaryEmail,
            String legalEntityName,
            String departmentName,
            String positionName,
            Long businessId,
            String businessName,
            String roleCode,
            String roleName,
            String remarks,
            LocalDateTime regDtm
    ) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.secondaryEmail = secondaryEmail;
        this.legalEntityName = legalEntityName;
        this.departmentName = departmentName;
        this.positionName = positionName;
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.remarks = remarks;
        this.regDtm = regDtm;
    }
}
