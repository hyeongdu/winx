package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Staffing user")
public class StaffingUserResponse {
    @Schema(description = "User id", example = "1001")
    private Long id;
    @Schema(description = "User name", example = "Hong Gil Dong")
    private String name;
    @Schema(description = "Email", example = "hong.gildong@lge.com")
    private String email;
    @Schema(description = "Department code", example = "D001")
    private String departmentCode;
    @Schema(description = "Department name", example = "Strategic Planning Team")
    private String departmentName;
    @Schema(description = "Position name", example = "Manager")
    private String positionName;
    @Schema(description = "Role code", example = "05")
    private String roleCode;
    @Schema(description = "Role name", example = "PMO")
    private String roleName;
    @Schema(description = "Eligible for staffing", example = "true")
    private Boolean eligible;

    public StaffingUserResponse(Long id, String name, String email,
            String departmentCode, String departmentName, String positionName,
            String roleCode, String roleName, Boolean eligible) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.positionName = positionName;
        this.roleCode = roleCode;
        this.roleName = roleName;
        this.eligible = eligible;
    }
}
