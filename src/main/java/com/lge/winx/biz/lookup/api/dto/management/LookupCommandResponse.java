package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Lookup 등록/수정 응답")
public class LookupCommandResponse {

    @Schema(description = "코드")
    private String code;

    @Schema(description = "성공 여부")
    private boolean isSuccess;
}
