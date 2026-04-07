package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "모듈 전용 수정 요청 (리소스가 /modules 이므로 노드 타입은 서버에서 module 로 고정)")
public class NodeModuleUpdateRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @NotBlank
    @Schema(description = "모듈 이름", example = "Module A")
    private String name;

    @NotEmpty
    @Schema(description = "Measure Type 코드 목록(필수, 최소 1개). 전달한 목록 기준으로 DB 매핑을 전체 동기화합니다(누락분 삭제, 신규 삽입).")
    private List<@NotBlank String> measureTypeCodes;
}
