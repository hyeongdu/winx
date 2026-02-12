package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure Account(계정) 관리 목록 항목")
public class MeasureAccountManagementResponse {

    @Schema(description = "Level 1 계정 정보 (level1 행: 본인, level2 행: 부모)")
    private MeasureAccountLevelInfo level1;
    @Schema(description = "Level 2 계정 정보 (level1 행: 없음, level2 행: 본인)")
    private MeasureAccountLevelInfo level2;
    @Schema(description = "설명")
    private String description;
    @Schema(description = "정렬 순서")
    private Integer sortOrder;
    @Schema(description = "합계 여부")
    private Boolean isTotal;
    @Schema(description = "표시 여부")
    private Boolean isDisplay;
    @Schema(description = "사용 여부")
    private Boolean isActive;
    @Schema(description = "등록자 ID")
    private String regId;
    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;
    @Schema(description = "수정자 ID")
    private String updId;
    @Schema(description = "수정 일시")
    private LocalDateTime updDtm;
}
