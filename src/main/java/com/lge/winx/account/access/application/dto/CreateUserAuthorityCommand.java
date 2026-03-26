package com.lge.winx.account.access.application.dto;

public record CreateUserAuthorityCommand(
        String email,
        String roleCode,
        String remarks
) {
}
