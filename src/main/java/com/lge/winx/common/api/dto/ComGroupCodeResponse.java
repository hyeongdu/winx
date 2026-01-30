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
@Schema(description = "공통 그룹 코드 (com_group_code)")
public class ComGroupCodeResponse {

    @Schema(description = "그룹 코드")
    private String groupCode;

    @Schema(description = "명칭 (lang 파라미터에 따라 한글 또는 영문)")
    private String name;

    @Schema(description = "설명")
    private String description;
}
