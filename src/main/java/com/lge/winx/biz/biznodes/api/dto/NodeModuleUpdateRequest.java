package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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

    @Schema(description = "Measure Type 코드 목록(선택). 미전달(null) 시 매핑 유지. 전달 시 목록과 DB를 전체 동기화(누락분 삭제, 신규 삽입). 빈 배열이면 매핑 전부 삭제.")
    private List<String> measureTypeCodes;
}
