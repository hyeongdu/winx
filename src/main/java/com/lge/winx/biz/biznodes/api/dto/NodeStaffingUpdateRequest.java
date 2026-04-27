package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "노드 담당자 수정 요청")
public class NodeStaffingUpdateRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @NotNull
    @Schema(description = "권한 상속 분리 여부", example = "false")
    private Boolean isAuthInheritanceDetached;

    @NotNull
    @Schema(description = "PMO 사용자 ID", example = "2")
    private Long pmoId;

    @NotNull
    @Schema(description = "Module Leader 사용자 ID", example = "3")
    private Long moduleLeaderId;

    @NotNull
    @Schema(description = "Module Controller 사용자 ID", example = "31")
    private Long moduleControllerId;

    @NotNull
    @Schema(description = "Board Coach 사용자 ID", example = "40")
    private Long boardCoachId;
}
