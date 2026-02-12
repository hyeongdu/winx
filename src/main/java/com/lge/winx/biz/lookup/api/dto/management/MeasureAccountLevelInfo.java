package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Measure Account 레벨 정보 (code, name, nameEn)")
public class MeasureAccountLevelInfo {

    @Schema(description = "코드")
    private String code;
    @Schema(description = "한글 명칭")
    private String name;
    @Schema(description = "영문 명칭")
    private String nameEn;
}
