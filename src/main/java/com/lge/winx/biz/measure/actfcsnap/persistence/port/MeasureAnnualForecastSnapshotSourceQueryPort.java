package com.lge.winx.biz.measure.actfcsnap.persistence.port;

import java.math.BigDecimal;
import java.util.List;

public interface MeasureAnnualForecastSnapshotSourceQueryPort {

    /** captureYear 구간에 포함되는 활성 Measure 후보 + IL2+는 해당 연도 potential_detail 월별 합계. */
    List<SnapshotSourceRow> findSnapshotSourceRows(Long businessId, int captureYear);

    final class SnapshotSourceRow {
        private final Long nodeBusinessId;
        private final Long nodeModuleId;
        private final Long nodeWorkstreamId;
        private final Long nodeProjectId;
        private final Long nodeInitiativeId;
        private final Long nodeMeasureId;
        private final String measureStatusCode;
        private final String measureLevelCode;
        private final String currencyCode;
        private final BigDecimal totalAmountJan;
        private final BigDecimal totalAmountFeb;
        private final BigDecimal totalAmountMar;
        private final BigDecimal totalAmountApr;
        private final BigDecimal totalAmountMay;
        private final BigDecimal totalAmountJun;
        private final BigDecimal totalAmountJul;
        private final BigDecimal totalAmountAug;
        private final BigDecimal totalAmountSep;
        private final BigDecimal totalAmountOct;
        private final BigDecimal totalAmountNov;
        private final BigDecimal totalAmountDec;

        public SnapshotSourceRow(
                Long nodeBusinessId,
                Long nodeModuleId,
                Long nodeWorkstreamId,
                Long nodeProjectId,
                Long nodeInitiativeId,
                Long nodeMeasureId,
                String measureStatusCode,
                String measureLevelCode,
                String currencyCode,
                BigDecimal totalAmountJan,
                BigDecimal totalAmountFeb,
                BigDecimal totalAmountMar,
                BigDecimal totalAmountApr,
                BigDecimal totalAmountMay,
                BigDecimal totalAmountJun,
                BigDecimal totalAmountJul,
                BigDecimal totalAmountAug,
                BigDecimal totalAmountSep,
                BigDecimal totalAmountOct,
                BigDecimal totalAmountNov,
                BigDecimal totalAmountDec) {
            this.nodeBusinessId = nodeBusinessId;
            this.nodeModuleId = nodeModuleId;
            this.nodeWorkstreamId = nodeWorkstreamId;
            this.nodeProjectId = nodeProjectId;
            this.nodeInitiativeId = nodeInitiativeId;
            this.nodeMeasureId = nodeMeasureId;
            this.measureStatusCode = measureStatusCode;
            this.measureLevelCode = measureLevelCode;
            this.currencyCode = currencyCode;
            this.totalAmountJan = totalAmountJan;
            this.totalAmountFeb = totalAmountFeb;
            this.totalAmountMar = totalAmountMar;
            this.totalAmountApr = totalAmountApr;
            this.totalAmountMay = totalAmountMay;
            this.totalAmountJun = totalAmountJun;
            this.totalAmountJul = totalAmountJul;
            this.totalAmountAug = totalAmountAug;
            this.totalAmountSep = totalAmountSep;
            this.totalAmountOct = totalAmountOct;
            this.totalAmountNov = totalAmountNov;
            this.totalAmountDec = totalAmountDec;
        }

        public Long getNodeBusinessId() { return nodeBusinessId; }
        public Long getNodeModuleId() { return nodeModuleId; }
        public Long getNodeWorkstreamId() { return nodeWorkstreamId; }
        public Long getNodeProjectId() { return nodeProjectId; }
        public Long getNodeInitiativeId() { return nodeInitiativeId; }
        public Long getNodeMeasureId() { return nodeMeasureId; }
        public String getMeasureStatusCode() { return measureStatusCode; }
        public String getMeasureLevelCode() { return measureLevelCode; }
        public String getCurrencyCode() { return currencyCode; }
        public BigDecimal getTotalAmountJan() { return totalAmountJan; }
        public BigDecimal getTotalAmountFeb() { return totalAmountFeb; }
        public BigDecimal getTotalAmountMar() { return totalAmountMar; }
        public BigDecimal getTotalAmountApr() { return totalAmountApr; }
        public BigDecimal getTotalAmountMay() { return totalAmountMay; }
        public BigDecimal getTotalAmountJun() { return totalAmountJun; }
        public BigDecimal getTotalAmountJul() { return totalAmountJul; }
        public BigDecimal getTotalAmountAug() { return totalAmountAug; }
        public BigDecimal getTotalAmountSep() { return totalAmountSep; }
        public BigDecimal getTotalAmountOct() { return totalAmountOct; }
        public BigDecimal getTotalAmountNov() { return totalAmountNov; }
        public BigDecimal getTotalAmountDec() { return totalAmountDec; }
    }
}
