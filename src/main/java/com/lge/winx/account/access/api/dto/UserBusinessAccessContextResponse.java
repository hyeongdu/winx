package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "사용자 사업 권한 context 응답")
public class UserBusinessAccessContextResponse {
    @Schema(description = "사업 ID")
    private Long businessId;
    @Schema(description = "사업명")
    private String businessName;
    @Schema(description = "권한 코드")
    private String roleCode;
    @Schema(description = "권한명")
    private String roleName;

    public UserBusinessAccessContextResponse(Long businessId, String businessName, String roleCode, String roleName) {
        this.businessId = businessId;
        this.businessName = businessName;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }
}
