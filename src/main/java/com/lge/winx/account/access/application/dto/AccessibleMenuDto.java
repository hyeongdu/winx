package com.lge.winx.account.access.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AccessibleMenuDto {

    private String code;
    private String name;
    private String parentCode;
    private Integer level;

    public AccessibleMenuDto(String code, String name, String parentCode, Integer level) {
        this.code = code;
        this.name = name;
        this.parentCode = parentCode;
        this.level = level;
    }
}
