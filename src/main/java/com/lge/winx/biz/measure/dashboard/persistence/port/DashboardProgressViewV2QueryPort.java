package com.lge.winx.biz.measure.dashboard.persistence.port;

import com.lge.winx.fx.domain.enums.CurrencyCode;
import java.math.BigDecimal;
import java.util.List;

public interface DashboardProgressViewV2QueryPort {

    long findSnapshotTotals(Long businessId, int year, EffectiveFilter effectiveFilter);

    List<CurrencyMonthlyAmountRow> findSnapshotMonthlyPotentialByCurrency(
            Long businessId, int year, EffectiveFilter effectiveFilter);

    List<DimensionAggregateRow> findDimensionAggregates(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension);

    List<DimensionMonthlyRow> findDimensionMonthlyPotential(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension);

    List<DimensionSnapshotRow> findDimensionSnapshotAnnualRows(
            Long businessId, int year, EffectiveFilter filter, DimensionType dimension, CurrencyCode currency);

    List<LevelAggregateRow> findLevelAggregates(
            Long businessId, int year, EffectiveFilter effectiveFilter);

    List<LevelMonthlyRow> findLevelMonthlyPotential(
            Long businessId, int year, EffectiveFilter effectiveFilter);

    List<LevelSnapshotRow> findLevelSnapshotAnnualRows(
            Long businessId, int year, EffectiveFilter effectiveFilter, CurrencyCode currency);

    List<String> findSnapshotCaptureMonths(
            Long businessId, int year, EffectiveFilter effectiveFilter, CurrencyCode currency);

    enum FilterType { NONE, MODULE, WORKSTREAM, PROJECT, INITIATIVE }

    enum DimensionType { MODULE, WORKSTREAM, PROJECT, INITIATIVE, MEASURE }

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
        private final BigDecimal amountJan, amountFeb, amountMar, amountApr,
                                 amountMay, amountJun, amountJul, amountAug,
                                 amountSep, amountOct, amountNov, amountDec;

        public CurrencyMonthlyAmountRow(String currencyCode,
                BigDecimal amountJan, BigDecimal amountFeb, BigDecimal amountMar, BigDecimal amountApr,
                BigDecimal amountMay, BigDecimal amountJun, BigDecimal amountJul, BigDecimal amountAug,
                BigDecimal amountSep, BigDecimal amountOct, BigDecimal amountNov, BigDecimal amountDec) {
            this.currencyCode = currencyCode;
            this.amountJan = amountJan; this.amountFeb = amountFeb; this.amountMar = amountMar;
            this.amountApr = amountApr; this.amountMay = amountMay; this.amountJun = amountJun;
            this.amountJul = amountJul; this.amountAug = amountAug; this.amountSep = amountSep;
            this.amountOct = amountOct; this.amountNov = amountNov; this.amountDec = amountDec;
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

    final class DimensionAggregateRow {
        private final Long id;
        private final String name;
        private final String type; // ✅ 추가: "module" | "workstream" | "project" | "initiative" | "measure"
        private final long measureCount;
        private final BigDecimal potentialTotal;

        public DimensionAggregateRow(Long id, String name, String type, long measureCount, BigDecimal potentialTotal) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.measureCount = measureCount;
            this.potentialTotal = potentialTotal;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getType() { return type; }
        public long getMeasureCount() { return measureCount; }
        public BigDecimal getPotentialTotal() { return potentialTotal; }
    }

    final class DimensionMonthlyRow {
        private final Long id;
        private final String name;
        private final String type; // ✅ 추가
        private final String currencyCode;
        private final BigDecimal amountJan, amountFeb, amountMar, amountApr,
                                 amountMay, amountJun, amountJul, amountAug,
                                 amountSep, amountOct, amountNov, amountDec;

        public DimensionMonthlyRow(Long id, String name, String type, String currencyCode,
                BigDecimal amountJan, BigDecimal amountFeb, BigDecimal amountMar, BigDecimal amountApr,
                BigDecimal amountMay, BigDecimal amountJun, BigDecimal amountJul, BigDecimal amountAug,
                BigDecimal amountSep, BigDecimal amountOct, BigDecimal amountNov, BigDecimal amountDec) {
            this.id = id; this.name = name; this.type = type; this.currencyCode = currencyCode;
            this.amountJan = amountJan; this.amountFeb = amountFeb; this.amountMar = amountMar;
            this.amountApr = amountApr; this.amountMay = amountMay; this.amountJun = amountJun;
            this.amountJul = amountJul; this.amountAug = amountAug; this.amountSep = amountSep;
            this.amountOct = amountOct; this.amountNov = amountNov; this.amountDec = amountDec;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getType() { return type; }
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

    final class LevelMonthlyRow {
        private final String levelCode;
        private final String currencyCode;
        private final BigDecimal amountJan, amountFeb, amountMar, amountApr,
                                 amountMay, amountJun, amountJul, amountAug,
                                 amountSep, amountOct, amountNov, amountDec;

        public LevelMonthlyRow(String levelCode, String currencyCode,
                BigDecimal amountJan, BigDecimal amountFeb, BigDecimal amountMar, BigDecimal amountApr,
                BigDecimal amountMay, BigDecimal amountJun, BigDecimal amountJul, BigDecimal amountAug,
                BigDecimal amountSep, BigDecimal amountOct, BigDecimal amountNov, BigDecimal amountDec) {
            this.levelCode = levelCode; this.currencyCode = currencyCode;
            this.amountJan = amountJan; this.amountFeb = amountFeb; this.amountMar = amountMar;
            this.amountApr = amountApr; this.amountMay = amountMay; this.amountJun = amountJun;
            this.amountJul = amountJul; this.amountAug = amountAug; this.amountSep = amountSep;
            this.amountOct = amountOct; this.amountNov = amountNov; this.amountDec = amountDec;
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

    final class DimensionSnapshotRow {
        private final String captureMonth;
        private final Long id;
        private final String name;
        private final String type;
        private final String currencyCode;
        private final BigDecimal amountJan, amountFeb, amountMar, amountApr,
                                 amountMay, amountJun, amountJul, amountAug,
                                 amountSep, amountOct, amountNov, amountDec;

        public DimensionSnapshotRow(String captureMonth, Long id, String name, String type, String currencyCode,
                BigDecimal amountJan, BigDecimal amountFeb, BigDecimal amountMar, BigDecimal amountApr,
                BigDecimal amountMay, BigDecimal amountJun, BigDecimal amountJul, BigDecimal amountAug,
                BigDecimal amountSep, BigDecimal amountOct, BigDecimal amountNov, BigDecimal amountDec) {
            this.captureMonth = captureMonth;
            this.id = id;
            this.name = name;
            this.type = type;
            this.currencyCode = currencyCode;
            this.amountJan = amountJan; this.amountFeb = amountFeb; this.amountMar = amountMar;
            this.amountApr = amountApr; this.amountMay = amountMay; this.amountJun = amountJun;
            this.amountJul = amountJul; this.amountAug = amountAug; this.amountSep = amountSep;
            this.amountOct = amountOct; this.amountNov = amountNov; this.amountDec = amountDec;
        }

        public String getCaptureMonth() { return captureMonth; }
        public Long getId() { return id; }
        public String getName() { return name; }
        public String getType() { return type; }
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

    final class LevelSnapshotRow {
        private final String captureMonth;
        private final String levelCode;
        private final String currencyCode;
        private final BigDecimal amountJan, amountFeb, amountMar, amountApr,
                                 amountMay, amountJun, amountJul, amountAug,
                                 amountSep, amountOct, amountNov, amountDec;

        public LevelSnapshotRow(String captureMonth, String levelCode, String currencyCode,
                BigDecimal amountJan, BigDecimal amountFeb, BigDecimal amountMar, BigDecimal amountApr,
                BigDecimal amountMay, BigDecimal amountJun, BigDecimal amountJul, BigDecimal amountAug,
                BigDecimal amountSep, BigDecimal amountOct, BigDecimal amountNov, BigDecimal amountDec) {
            this.captureMonth = captureMonth;
            this.levelCode = levelCode;
            this.currencyCode = currencyCode;
            this.amountJan = amountJan; this.amountFeb = amountFeb; this.amountMar = amountMar;
            this.amountApr = amountApr; this.amountMay = amountMay; this.amountJun = amountJun;
            this.amountJul = amountJul; this.amountAug = amountAug; this.amountSep = amountSep;
            this.amountOct = amountOct; this.amountNov = amountNov; this.amountDec = amountDec;
        }

        public String getCaptureMonth() { return captureMonth; }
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
