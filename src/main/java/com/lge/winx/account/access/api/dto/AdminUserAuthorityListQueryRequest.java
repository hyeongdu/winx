package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

@Schema(description = "Admin User Information 검색 조건")
public record AdminUserAuthorityListQueryRequest(
        @Positive
        @Schema(description = "사업 ID", example = "1")
        Long businessId,

        @Schema(description = "사용자명", example = "홍길동")
        String userName,

        @Schema(description = "법인명", example = "LG전자")
        String legalEntityName,

        @Schema(description = "부서명", example = "사업개선팀")
        String departmentName,

        @Schema(description = "이메일", example = "hong@lg.com")
        String email,

        @Schema(description = "역할 코드", example = "05")
        String roleCode
) {
}
