package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "담당자 정보")
public class StaffingUserResponse {
    @Schema(description = "사용자 ID")
    private Long id;
    @Schema(description = "사용자명")
    private String name;
    @Schema(description = "이메일")
    private String email;
    @Schema(description = "부서")
    private CodeNameResponse department;
    @Schema(description = "직급")
    private CodeNameResponse position;
    @Schema(description = "권한")
    private CodeNameResponse role;

    public StaffingUserResponse(Long id, String name, String email,
            CodeNameResponse department, CodeNameResponse position, CodeNameResponse role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.position = position;
        this.role = role;
    }
}
