package com.lge.winx.biz.freezing.api.dto.res;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FreezingPotentialHistoryRes {

    @Schema(description = "번호 (일련번호)")
    private Long id;

    @Schema(description = "기준년도")
    private Integer year;

    @Schema(description = "기준월")
    private Integer month;

    @Schema(description = "등록일시")
    private LocalDateTime registeredDate;

    @Schema(description = "등록자")
    private String registererName;

    @Schema(description = "등록자 직급")
    private String registererPosition;
}
