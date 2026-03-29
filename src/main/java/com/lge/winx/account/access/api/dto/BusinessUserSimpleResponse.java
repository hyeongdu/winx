package com.lge.winx.account.access.api.dto;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "사업별 사용자 간단 조회 응답")
public class BusinessUserSimpleResponse {

    @Schema(description = "사용자 ID", example = "1")
    private final Long id;

    @Schema(description = "사용자명", example = "홍길동")
    private final String name;

    public static BusinessUserSimpleResponse from(BusinessUserSimpleDto dto) {
        return new BusinessUserSimpleResponse(dto.getId(), dto.getName());
    }
}
