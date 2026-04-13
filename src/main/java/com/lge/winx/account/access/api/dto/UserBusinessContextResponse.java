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
    @Schema(description = "권한 코드")
    private String roleCode;
    @Schema(description = "권한 이름")
    private String roleName;
    @Schema(description = "부서 코드")
    private String departmentCode;
    @Schema(description = "부서명")
    private String departmentName;
    @Schema(description = "legal entity code")
    private String legalEntityCode;
    @Schema(description = "legal entity name")
    private String legalEntityName;
    @Schema(description = "직책 코드")
    private String positionCode;
    @Schema(description = "직책명")
    private String positionName;

    public UserBusinessContextResponse(Long userId, String userName, String roleCode, String roleName,
            String departmentCode, String departmentName, String legalEntityCode, String legalEntityName,
            String positionCode, String positionName) {
        this.userId = userId;
        this.userName = userName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.legalEntityCode = legalEntityCode;
        this.legalEntityName = legalEntityName;
        this.positionCode = positionCode;
        this.positionName = positionName;
    }
}
