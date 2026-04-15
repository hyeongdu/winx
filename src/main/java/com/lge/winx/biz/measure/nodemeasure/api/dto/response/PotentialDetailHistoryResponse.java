package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 이력 응답 DTO")
public class PotentialDetailHistoryResponse {

    @Schema(description = "히스토리 ID")
    private Long historyId;

    @Schema(description = "실행 Potential ID (measure_potential.id)")
    private Long measurePotentialId;

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "수정 유형 (최초등록, 수정 등)")
    private ComCodeResponse potentialChangeType;

    @Schema(description = "수정 일시")
    private LocalDateTime modifiedAt;

    @Schema(description = "수정자 이름")
    private String modifiedBy;

    @Schema(description = "계정 명")
    private String accountName;

    @Schema(description = "통화 코드", example = "USD")
    private String currency;

    @Schema(description = "해당 스냅샷에서 금액·계정 등 변경이 있었으면 true (헤더 is_changed 및 계정 변경 플래그)")
    private Boolean isChanged;

    @Schema(description = "연도별 금액 상세 목록")
    private List<PotentialDetailHistoryItemResponse> details;
}
