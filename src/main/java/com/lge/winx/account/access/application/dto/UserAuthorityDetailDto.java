package com.lge.winx.account.access.application.dto;

import java.time.LocalDateTime;
import lombok.Getter;

@Getter
public class UserAuthorityDetailDto {

    private final Long userId;
    private final String userName;
    private final String email;
    private final String secondaryEmail;
    private final String legalEntityName;
    private final String departmentName;
    private final String positionName;
    private final String positionNameEn;
    private final Long businessId;
    private final String businessName;
    private final String roleCode;
    private final String roleName;
    private final String remarks;
    private final LocalDateTime regDtm;
    private final LocalDateTime updDtm;

    public UserAuthorityDetailDto(Long userId, String userName, String email, String secondaryEmail, String legalEntityName,
            String departmentName, String positionName, String positionNameEn, Long businessId, String businessName, String roleCode,
            String roleName, String remarks, LocalDateTime regDtm, LocalDateTime updDtm) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.secondaryEmail = secondaryEmail;
        this.legalEntityName = legalEntityName;
        this.departmentName = departmentName;
        this.positionName = positionName;
        this.positionNameEn = positionNameEn;
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.remarks = remarks;
        this.regDtm = regDtm;
        this.updDtm = updDtm;
    }
}
