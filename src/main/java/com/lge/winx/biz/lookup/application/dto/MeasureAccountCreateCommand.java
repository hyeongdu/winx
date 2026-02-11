package com.lge.winx.biz.lookup.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeasureAccountCreateCommand {
    private Integer level;
    private String parentCode;
    private String name;
    private String nameEn;
    private Integer sortOrder;
    private Boolean isTotal;
    private Boolean isDisplay;
    private Boolean isActive;
}
