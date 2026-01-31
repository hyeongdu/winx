package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "사용자-사업 권한 컨텍스트 응답")
public class UserBusinessContextResponse {
    @Schema(description = "사용자 ID")
    private Long userId;
    @Schema(description = "사용자 이름")
    private String userName;
    @Schema(description = "사업 ID")
    private Long businessId;
    @Schema(description = "사업 이름")
    private String businessName;
    @Schema(description = "권한 코드")
    private String roleCode;
    @Schema(description = "권한 이름")
    private String roleName;

    public UserBusinessContextResponse(Long userId, String userName, Long businessId, String businessName,
            String roleCode, String roleName) {
        this.userId = userId;
        this.userName = userName;
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }
}
