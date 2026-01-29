package com.lge.winx.common.api.dto;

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
@Schema(description = "공통 그룹 코드 항목 (com_group_code)")
public class ComGroupCodeItemDto {

    @Schema(description = "그룹 코드")
    private String groupCode;

    @Schema(description = "명칭 (한글)")
    private String name;

    @Schema(description = "명칭 (영문)")
    private String nameEn;

    @Schema(description = "설명")
    private String description;
}
