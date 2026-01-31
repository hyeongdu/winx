package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "사용자-사업 권한 코드 응답")
public class UserBusinessRoleResponse {
    @Schema(description = "권한 코드")
    private String roleCode;

    public UserBusinessRoleResponse(String roleCode) {
        this.roleCode = roleCode;
    }
}
