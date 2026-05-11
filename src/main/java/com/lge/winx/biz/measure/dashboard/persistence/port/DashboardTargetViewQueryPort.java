package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface DashboardTargetViewQueryPort {

    Map<Long, String> findActiveModuleNames(Long businessId);

    List<ModuleMonthlyTargetRow> findModuleMonthlyTargets(Long businessId, int year);

    List<ModuleMonthlyPotentialRow> findSnapshotMonthlyPotentialByModule(Long businessId, int year);

    MeasureListSlice findTargetViewMeasureSlice(
            Long businessId,
            int year,
            Long moduleId,
            int fromMonth,
            int toMonth,
            String cursor,
            int size);

    final class ModuleMonthlyTargetRow {
        private final Long moduleId;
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

        public ModuleMonthlyTargetRow(
                Long moduleId,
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

    final class ModuleMonthlyPotentialRow {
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

        public ModuleMonthlyPotentialRow(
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

    final class MeasureListItemRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final String name;
        private final Long measureOwnerId;
        private final Boolean isSecure;
        private final String measureStatusCode;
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

        public MeasureListItemRow(
                Long nodeMeasureId,
                String trackingId,
                String name,
                Long measureOwnerId,
                Boolean isSecure,
                String measureStatusCode,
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
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.name = name;
            this.measureOwnerId = measureOwnerId;
            this.isSecure = isSecure;
            this.measureStatusCode = measureStatusCode;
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

        public Long getNodeMeasureId() { return nodeMeasureId; }
        public String getTrackingId() { return trackingId; }
        public String getName() { return name; }
        public Long getMeasureOwnerId() { return measureOwnerId; }
        public Boolean getIsSecure() { return isSecure; }
        public String getMeasureStatusCode() { return measureStatusCode; }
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
        public BigDecimal getAmountAt(int month1Based) {
            return switch (month1Based) {
                case 1 -> amountJan;
                case 2 -> amountFeb;
                case 3 -> amountMar;
                case 4 -> amountApr;
                case 5 -> amountMay;
                case 6 -> amountJun;
                case 7 -> amountJul;
                case 8 -> amountAug;
                case 9 -> amountSep;
                case 10 -> amountOct;
                case 11 -> amountNov;
                case 12 -> amountDec;
                default -> throw new IllegalArgumentException("Invalid month: " + month1Based);
            };
        }
    }

    final class MeasureListSlice {
        private final boolean hasNext;
        private final String nextCursor;
        private final List<MeasureListItemRow> rows;

        public MeasureListSlice(boolean hasNext, String nextCursor, List<MeasureListItemRow> rows) {
            this.hasNext = hasNext;
            this.nextCursor = nextCursor;
            this.rows = rows;
        }

        public boolean isHasNext() { return hasNext; }
        public String getNextCursor() { return nextCursor; }
        public List<MeasureListItemRow> getRows() { return rows; }
    }
}
