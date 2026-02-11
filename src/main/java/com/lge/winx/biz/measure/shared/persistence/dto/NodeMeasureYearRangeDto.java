package com.lge.winx.biz.measure.shared.persistence.dto;

import lombok.Getter;

@Getter
public class NodeMeasureYearRangeDto {
    private final Integer startYear;
    private final Integer endYear;

    public NodeMeasureYearRangeDto(Integer startYear, Integer endYear) {
        this.startYear = startYear;
        this.endYear = endYear;
    }
}

