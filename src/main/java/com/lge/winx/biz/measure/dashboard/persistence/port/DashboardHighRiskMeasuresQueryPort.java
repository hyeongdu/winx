package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface DashboardHighRiskMeasuresQueryPort {

    List<IdleRow> findIdleTopMeasures(Long businessId, int year, int size);

    List<ShortfallMonthlyRawRow> findShortfallPlanMonthlyByMeasure(Long businessId, int year);

    List<ShortfallMonthlyRawRow> findShortfallPotentialMonthlyByMeasure(Long businessId, int year);

    List<OverdueRow> findOverdueTopMeasures(Long businessId, int year, int size);

    final class IdleRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final String moduleName;
        private final String measureName;
        private final String measureLevelCode;
        private final Long ownerId;
        private final String ownerName;
        private final LocalDateTime lastUpdate;

        public IdleRow(
                Long nodeMeasureId,
                String trackingId,
                String moduleName,
                String measureName,
                String measureLevelCode,
                Long ownerId,
                String ownerName,
                LocalDateTime lastUpdate) {
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.moduleName = moduleName;
            this.measureName = measureName;
            this.measureLevelCode = measureLevelCode;
            this.ownerId = ownerId;
            this.ownerName = ownerName;
            this.lastUpdate = lastUpdate;
        }

        public Long getNodeMeasureId() { return nodeMeasureId; }
        public String getTrackingId() { return trackingId; }
        public String getModuleName() { return moduleName; }
        public String getMeasureName() { return measureName; }
        public String getMeasureLevelCode() { return measureLevelCode; }
        public Long getOwnerId() { return ownerId; }
        public String getOwnerName() { return ownerName; }
        public LocalDateTime getLastUpdate() { return lastUpdate; }
    }

    final class ShortfallMonthlyRawRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final String moduleName;
        private final String measureName;
        private final Long ownerId;
        private final String ownerName;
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

        public ShortfallMonthlyRawRow(
                Long nodeMeasureId,
                String trackingId,
                String moduleName,
                String measureName,
                Long ownerId,
                String ownerName,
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
            this.moduleName = moduleName;
            this.measureName = measureName;
            this.ownerId = ownerId;
            this.ownerName = ownerName;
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
        public String getModuleName() { return moduleName; }
        public String getMeasureName() { return measureName; }
        public Long getOwnerId() { return ownerId; }
        public String getOwnerName() { return ownerName; }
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

        public List<BigDecimal> monthlyValues() {
            return List.of(
                    amountJan,
                    amountFeb,
                    amountMar,
                    amountApr,
                    amountMay,
                    amountJun,
                    amountJul,
                    amountAug,
                    amountSep,
                    amountOct,
                    amountNov,
                    amountDec);
        }
    }

    final class OverdueRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final String moduleName;
        private final String measureName;
        private final Long ownerId;
        private final String ownerName;
        private final LocalDate planEndDate;
        private final LocalDate endDate;
        private final Integer diffEndDay;

        public OverdueRow(
                Long nodeMeasureId,
                String trackingId,
                String moduleName,
                String measureName,
                Long ownerId,
                String ownerName,
                LocalDate planEndDate,
                LocalDate endDate,
                Integer diffEndDay) {
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.moduleName = moduleName;
            this.measureName = measureName;
            this.ownerId = ownerId;
            this.ownerName = ownerName;
            this.planEndDate = planEndDate;
            this.endDate = endDate;
            this.diffEndDay = diffEndDay;
        }

        public Long getNodeMeasureId() { return nodeMeasureId; }
        public String getTrackingId() { return trackingId; }
        public String getModuleName() { return moduleName; }
        public String getMeasureName() { return measureName; }
        public Long getOwnerId() { return ownerId; }
        public String getOwnerName() { return ownerName; }
        public LocalDate getPlanEndDate() { return planEndDate; }
        public LocalDate getEndDate() { return endDate; }
        public Integer getDiffEndDay() { return diffEndDay; }
    }
}
