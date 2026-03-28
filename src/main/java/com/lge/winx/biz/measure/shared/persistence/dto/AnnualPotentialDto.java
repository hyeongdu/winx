package com.lge.winx.biz.measure.shared.persistence.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AnnualPotentialDto {
    private Long nodeMeasureId;
    private BigDecimal totalAmount;
}
