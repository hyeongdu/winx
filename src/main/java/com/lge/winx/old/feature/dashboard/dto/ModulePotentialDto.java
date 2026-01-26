package com.lge.winx.old.feature.dashboard.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ModulePotentialDto {
    private Long moduleId;
    private String moduleName;
    private BigDecimal totalTarget;  // 전체 목표 금액 합계
    private BigDecimal totalActual;  // 전체 실적 금액 합계
    private List<MonthlyPotentialDto> monthlyData;  // 월별 데이터
    
    public ModulePotentialDto() {
        this.monthlyData = new ArrayList<>();
    }
    
    @Data
    public static class MonthlyPotentialDto {
        private Integer year;
        private Integer month;
        private BigDecimal targetAmount;
        private BigDecimal actualAmount;
    }
}

