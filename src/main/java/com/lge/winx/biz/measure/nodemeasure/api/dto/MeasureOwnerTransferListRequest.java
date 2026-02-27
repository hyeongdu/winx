package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 소유자 이관 대상 목록 조회 요청")
@ToString
public class MeasureOwnerTransferListRequest {

    @NotNull(message = "nodeBusinessId는 필수값입니다.")
    @Schema(description = "사업(비즈니스) ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @Schema(description = "Tracking ID / Name 검색 (nullable)")
    private String keyword;

    @Schema(description = "노드 타입 (module, workstream, project, initiative 등, nullable)")
    private NodeType nodeType;

    @Schema(description = "노드 ID (nodeType에 해당하는 노드 ID, nullable)")
    private Long nodeId;

    @Schema(description = "Page number (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "Page size", example = "20")
    private Integer size = 20;

    @Schema(description = "Sort", example = "regDtm,desc")
    private String sort = "regDtm,desc";
}
