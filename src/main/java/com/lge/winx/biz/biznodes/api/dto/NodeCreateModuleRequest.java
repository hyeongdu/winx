package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "모듈 전용 생성 요청 (노드 타입은 module 로 고정, 부모는 항상 해당 사업 직속 — POST /v2/nodes 로 폴더 하위 모듈 생성 가능)")
public class NodeCreateModuleRequest {

    @NotBlank
    @Schema(description = "모듈 이름", example = "테스트 모듈")
    private String name;

    @NotNull
    @Schema(description = "사업 ID (node_business_id)", example = "1")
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

    @NotEmpty
    @Schema(description = "연결할 Measure Type 코드 목록 (필수, 최소 1개). module_measure_type에 저장됩니다.")
    private List<@NotBlank String> measureTypeCodes;
}
