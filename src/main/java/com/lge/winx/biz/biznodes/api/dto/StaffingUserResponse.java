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
    @Schema(description = "Department")
    private CodeNameResponse department;
    @Schema(description = "Legal entity")
    private CodeNameResponse legalEntity;
    @Schema(description = "Position")
    private CodeNameResponse position;
    @Schema(description = "Role")
    private CodeNameResponse role;
    @Schema(description = "Eligible for staffing", example = "true")
    private Boolean eligible;

    public StaffingUserResponse(Long id, String name, String email,
            CodeNameResponse department, CodeNameResponse legalEntity, CodeNameResponse position,
            CodeNameResponse role, Boolean eligible) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.legalEntity = legalEntity;
        this.position = position;
        this.role = role;
        this.eligible = eligible;
    }
}
