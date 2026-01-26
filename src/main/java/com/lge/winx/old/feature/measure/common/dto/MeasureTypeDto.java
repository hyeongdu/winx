package com.lge.winx.old.feature.measure.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeasureTypeDto {
    private Integer id;
    private String categoryCode;
    private String categoryName;
    private Integer sortOrder;
    private Boolean useYn;
}
