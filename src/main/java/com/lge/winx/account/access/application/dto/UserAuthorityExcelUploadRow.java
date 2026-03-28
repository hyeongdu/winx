package com.lge.winx.account.access.application.dto;

public record UserAuthorityExcelUploadRow(
        int rowNo,
        String businessName,
        String email,
        String roleName,
        String remarks
) {
}
