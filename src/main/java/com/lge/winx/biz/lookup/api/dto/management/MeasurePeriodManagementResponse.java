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
@Schema(description = "Measure Period(기간) 관리 목록 항목")
public class MeasurePeriodManagementResponse {

    @Schema(description = "기간 코드")
    private String cd;
    @Schema(description = "연도")
    private String year;
    @Schema(description = "시작 연도 여부")
    private Boolean isStartYear;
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
