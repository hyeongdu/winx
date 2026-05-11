package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Business User Information 수정 요청 DTO")
public record UpdateUserAuthorityRequest(

        @Schema(description = "역할 코드 (SYSTEM_ADMIN 외 활성 권한 코드)", example = "05")
        @NotBlank(message = "roleCode는 필수입니다.")
        String roleCode,

        @Schema(description = "비고 (최대 4000자)", example = "수정된 담당자 역할")
        @Size(max = 4000, message = "remarks는 4000자를 초과할 수 없습니다.")
        String remarks,

        @Schema(description = "추가 이메일", example = "hong.secondary@lg.com")
        @Email(message = "secondaryEmail 형식이 올바르지 않습니다.")
        @Size(max = 100, message = "secondaryEmail은 100자를 초과할 수 없습니다.")
        String secondaryEmail
) {
}
