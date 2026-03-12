package com.lge.winx.biz.moduletarget.persistence.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ModuleTargetQueryPort {

    List<ModuleTargetRow> findTargetUploadList(
            Long businessId,
            Long moduleId,
            Integer startYear,
            Integer endYear);

    Optional<ModuleTargetRow> findTargetUploadDetail(
            Long businessId,
            Long targetId);

    final class ModuleTargetRow {
        private final Long moduleTargetId;
        private final Long moduleId;
        private final String moduleName;
        private final Integer year;
        private final String currencyCode;
        private final BigDecimal totalAmount;
        private final BigDecimal amountJan;
        private final BigDecimal amountFeb;
        private final BigDecimal amountMar;
        private final BigDecimal amountApr;
        private final BigDecimal amountMay;
        private final BigDecimal amountJun;
        private final BigDecimal amountJul;
        private final BigDecimal amountAug;
        private final BigDecimal amountSep;
        private final BigDecimal amountOct;
        private final BigDecimal amountNov;
        private final BigDecimal amountDec;

        public ModuleTargetRow(
                Long moduleTargetId,
                Long moduleId,
                String moduleName,
                Integer year,
                String currencyCode,
                BigDecimal totalAmount,
                BigDecimal amountJan,
                BigDecimal amountFeb,
                BigDecimal amountMar,
                BigDecimal amountApr,
                BigDecimal amountMay,
                BigDecimal amountJun,
                BigDecimal amountJul,
                BigDecimal amountAug,
                BigDecimal amountSep,
                BigDecimal amountOct,
                BigDecimal amountNov,
                BigDecimal amountDec) {
            this.moduleTargetId = moduleTargetId;
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.year = year;
            this.currencyCode = currencyCode;
            this.totalAmount = totalAmount;
            this.amountJan = amountJan;
            this.amountFeb = amountFeb;
            this.amountMar = amountMar;
            this.amountApr = amountApr;
            this.amountMay = amountMay;
            this.amountJun = amountJun;
            this.amountJul = amountJul;
            this.amountAug = amountAug;
            this.amountSep = amountSep;
            this.amountOct = amountOct;
            this.amountNov = amountNov;
            this.amountDec = amountDec;
        }

        public Long getModuleTargetId() { return moduleTargetId; }
        public Long getModuleId() { return moduleId; }
        public String getModuleName() { return moduleName; }
        public Integer getYear() { return year; }
        public String getCurrencyCode() { return currencyCode; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public BigDecimal getAmountJan() { return amountJan; }
        public BigDecimal getAmountFeb() { return amountFeb; }
        public BigDecimal getAmountMar() { return amountMar; }
        public BigDecimal getAmountApr() { return amountApr; }
        public BigDecimal getAmountMay() { return amountMay; }
        public BigDecimal getAmountJun() { return amountJun; }
        public BigDecimal getAmountJul() { return amountJul; }
        public BigDecimal getAmountAug() { return amountAug; }
        public BigDecimal getAmountSep() { return amountSep; }
        public BigDecimal getAmountOct() { return amountOct; }
        public BigDecimal getAmountNov() { return amountNov; }
        public BigDecimal getAmountDec() { return amountDec; }
    }
}
