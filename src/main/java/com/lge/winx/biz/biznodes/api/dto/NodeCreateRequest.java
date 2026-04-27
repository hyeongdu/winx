package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "노드 생성 요청")
public class NodeCreateRequest {

    @NotBlank
    @Schema(description = "생성할 노드 타입(module/workstream/project/initiative/measure)", example = "initiative")
    private String type;

    @NotBlank
    @Schema(description = "노드 이름", example = "I-W1-Dir2")
    private String name;

    @NotBlank
    @Schema(description = "상위 노드 타입(business/folder/module/workstream/project/initiative)", example = "workstream")
    private String parentType;

    @NotNull
    @Schema(description = "상위 노드 ID", example = "1")
    private Long parentId;

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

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

    @Schema(description = "노드 권한 상속 해제 여부(workstream/project/initiative/measure만 사용)", example = "false")
    private Boolean isAuthInheritanceDetached;

    @Schema(description = "Measure Owner 사용자 ID (measure 생성 시 필수)", example = "50")
    private Long measureOwnerId;
}
