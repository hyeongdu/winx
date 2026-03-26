package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Measure History 단건 아이템 응답")
public class MeasureHistoryItemResponse {

    @Schema(description = "Measure Log ID")
    private Long logId;

    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;

    @Schema(description = "단계 코드 (IL1, IL2, IL3 등)")
    private String measureLevelCode;

    @Schema(description = "유형 라벨 텍스트 (예: 상태변경, Task 정보 수정)")
    private String historyTypeLabel;

    @Schema(description = "measure_log.version (버전 관리 대상일 때)")
    private Integer version;

    @Schema(description = "이력 상세/설명 (예: IL3 상태: In Progress)")
    private List<String> description;

    @Schema(description = "작성자 이름 (없으면 ID)")
    private String regName;

    @Schema(description = "작성자 역할 (예: Measure Owner, System)")
    private String regRole;

    @Schema(description = "작성자 직급 (하드코딩 임시 값)")
    private String regPosition;

    @Schema(description = "코멘트 또는 비고")
    private String comment;
}
