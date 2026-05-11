package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "User Information 등록 요청")
public record CreateUserAuthorityRequest(
        @NotBlank
        @Email(message = "email 형식이 올바르지 않습니다.")
        @Schema(description = "사용자 이메일. @ 앞부분이 userCode로 사용됩니다.", example = "hong@lg.com")
        String email,

        @NotBlank
        @Schema(description = "역할 코드. 01~05만 허용됩니다.", example = "05")
        String roleCode,

        @Schema(description = "비고", example = "IAM에서 자동 등록")
        String remarks
) {
}
