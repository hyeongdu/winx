package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CodeNameDto {
    private String code;
    private String name;

    public CodeNameDto(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static CodeNameDto of(String code, String name) {
        return new CodeNameDto(code, name);
    }
}
