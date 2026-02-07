package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
/**
 * 패키지 내부 전용 DTO (외부에서 직접 사용하지 않음).
 */
@Schema(description = "수익화 섹션 DTO (필드 추가 예정)")
public class RealizationSectionResponse {

    @Schema(description = "승인 내역 목록")
    private List<ApprovalHistoryDto> approvalHistories;
}
