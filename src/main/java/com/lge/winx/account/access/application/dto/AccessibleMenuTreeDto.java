package com.lge.winx.account.access.application.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AccessibleMenuTreeDto {

    private String code;
    private String name;
    private String parentCode;
    private Integer level;
    private List<AccessibleMenuTreeDto> children;

    public AccessibleMenuTreeDto(String code, String name, String parentCode, Integer level) {
        this.code = code;
        this.name = name;
        this.parentCode = parentCode;
        this.level = level;
        this.children = new ArrayList<>();
    }
}
