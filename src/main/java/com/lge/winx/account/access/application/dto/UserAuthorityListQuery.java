package com.lge.winx.account.access.application.dto;

public record UserAuthorityListQuery(
        Long businessId,
        String userName,
        String legalEntityName,
        String departmentName,
        String email,
        String roleCode
) {
}
