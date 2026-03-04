package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface DashboardProgressViewQueryPort {

    Map<Long, String> findActiveModuleNames(Long businessId);

    SnapshotTotals findSnapshotTotals(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<CurrencyMonthlyAmountRow> findSnapshotMonthlyPotentialByCurrency(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<ModuleAggregateRow> findModuleAggregates(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<LevelAggregateRow> findLevelAggregates(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<ModuleMonthlyRow> findModuleMonthlyPotential(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<LevelMonthlyRow> findLevelMonthlyPotential(Long businessId, int year, EffectiveFilter effectiveFilter);

    enum FilterType {
        NONE,
        MODULE,
        WORKSTREAM,
        PROJECT,
        INITIATIVE
    }

    final class EffectiveFilter {
        private final FilterType type;
        private final Long id;

        public EffectiveFilter(FilterType type, Long id) {
            this.type = type;
            this.id = id;
        }

        public FilterType getType() { return type; }
        public Long getId() { return id; }
    }

    final class CurrencyMonthlyAmountRow {
        private final String currencyCode;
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

        public CurrencyMonthlyAmountRow(
                String currencyCode,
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
            this.currencyCode = currencyCode;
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

        public String getCurrencyCode() { return currencyCode; }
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

    final class ModuleAggregateRow {
        private final Long moduleId;
        private final String moduleName;
        private final long measureCount;
        private final BigDecimal potentialTotal;

        public ModuleAggregateRow(Long moduleId, String moduleName, long measureCount, BigDecimal potentialTotal) {
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.measureCount = measureCount;
            this.potentialTotal = potentialTotal;
        }

        public Long getModuleId() { return moduleId; }
        public String getModuleName() { return moduleName; }
        public long getMeasureCount() { return measureCount; }
        public BigDecimal getPotentialTotal() { return potentialTotal; }
    }

    final class SnapshotTotals {
        private final long measureCount;
        private final BigDecimal potentialTotal;

        public SnapshotTotals(long measureCount, BigDecimal potentialTotal) {
            this.measureCount = measureCount;
            this.potentialTotal = potentialTotal;
        }

        public long getMeasureCount() { return measureCount; }
        public BigDecimal getPotentialTotal() { return potentialTotal; }
    }

    final class LevelAggregateRow {
        private final String levelCode;
        private final long measureCount;
        private final BigDecimal potentialTotal;

        public LevelAggregateRow(String levelCode, long measureCount, BigDecimal potentialTotal) {
            this.levelCode = levelCode;
            this.measureCount = measureCount;
            this.potentialTotal = potentialTotal;
        }

        public String getLevelCode() { return levelCode; }
        public long getMeasureCount() { return measureCount; }
        public BigDecimal getPotentialTotal() { return potentialTotal; }
    }

    final class ModuleMonthlyRow {
        private final Long moduleId;
        private final String moduleName;
        private final String currencyCode;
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

        public ModuleMonthlyRow(
                Long moduleId,
                String moduleName,
                String currencyCode,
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
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.currencyCode = currencyCode;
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

        public Long getModuleId() { return moduleId; }
        public String getModuleName() { return moduleName; }
        public String getCurrencyCode() { return currencyCode; }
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

    final class LevelMonthlyRow {
        private final String levelCode;
        private final String currencyCode;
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

        public LevelMonthlyRow(
                String levelCode,
                String currencyCode,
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
            this.levelCode = levelCode;
            this.currencyCode = currencyCode;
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

        public String getLevelCode() { return levelCode; }
        public String getCurrencyCode() { return currencyCode; }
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
