package com.lge.winx.account.access.application.dto;

public record UpdateUserAuthorityCommand(
        String roleCode,
        String remarks,
        String secondaryEmail
) {
}
