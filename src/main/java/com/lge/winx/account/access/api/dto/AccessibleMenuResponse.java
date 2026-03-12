package com.lge.winx.account.access.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "접근 가능한 메뉴 응답")
public class AccessibleMenuResponse {

    @Schema(description = "메뉴 코드", example = "M001")
    private String code;

    @Schema(description = "메뉴명", example = "Dashboard")
    private String name;

    @Schema(description = "상위 메뉴 코드", example = "M000")
    private String parentCode;

    @Schema(description = "메뉴 레벨", example = "1")
    private Integer level;

    @Schema(description = "하위 메뉴 목록")
    private List<AccessibleMenuResponse> children;

    public AccessibleMenuResponse(String code, String name, String parentCode, Integer level) {
        this.code = code;
        this.name = name;
        this.parentCode = parentCode;
        this.level = level;
        this.children = new ArrayList<>();
    }
}