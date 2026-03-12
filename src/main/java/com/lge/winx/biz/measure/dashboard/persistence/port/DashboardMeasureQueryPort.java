package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface DashboardMeasureQueryPort {

    List<CurrencyMonthlyAmountRow> findSnapshotPotentialByCurrency(Long businessId, int year);

    List<CurrencyMonthlyAmountRow> findSnapshotPotentialByOwnerAndCurrency(Long businessId, int year, Long ownerId);

    List<CurrencyMonthlyAmountRow> findModuleTargetMonthlyTotal(Long businessId, int year);

    long countSnapshotMeasures(Long businessId, int year);

    long countSnapshotMeasuresByOwner(Long businessId, int year, Long ownerId);

    long countMonthlySubmittedMeasures(Long businessId, int year, int month);

    List<LevelCountRow> findSnapshotLevelCounts(Long businessId, int year);

    List<ModuleCountRow> findSnapshotModuleCounts(Long businessId, int year);
    
    Map<Long, String> findActiveModuleNames(Long businessId);

    List<MomHistoryEventRow> findMomHistoryEvents(Long businessId, int year, LocalDateTime from, LocalDateTime to);

    Map<Long, String> findLatestLevelBefore(Long businessId, int year, LocalDateTime before, List<Long> measureIds);

    Map<Long, Long> findModuleIdsByMeasureIds(List<Long> measureIds);

    final class LevelCountRow {
        private final String levelCode;
        private final long count;

        public LevelCountRow(String levelCode, long count) {
            this.levelCode = levelCode;
            this.count = count;
        }

        public String getLevelCode() {
            return levelCode;
        }

        public long getCount() {
            return count;
        }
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

    final class MonthlyAmountRow {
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

        public MonthlyAmountRow(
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

    final class ModuleCountRow {
        private final Long moduleId;
        private final String moduleName;
        private final long count;

        public ModuleCountRow(Long moduleId, String moduleName, long count) {
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.count = count;
        }

        public Long getModuleId() { return moduleId; }
        public String getModuleName() { return moduleName; }
        public long getCount() { return count; }
    }

    final class MomHistoryEventRow {
        private final Long historyId;
        private final Long measureId;
        private final String changeTypeCode;
        private final String levelCode;
        private final Long fromNodeModuleId;
        private final Long toNodeModuleId;
        private final Boolean changedLevel;
        private final Boolean changedModule;
        private final Boolean changedStatus;
        private final String statusCode;
        private final LocalDateTime regDtm;

        public MomHistoryEventRow(
                Long historyId,
                Long measureId,
                String changeTypeCode,
                String levelCode,
                Long fromNodeModuleId,
                Long toNodeModuleId,
                Boolean changedLevel,
                Boolean changedModule,
                Boolean changedStatus,
                String statusCode,
                LocalDateTime regDtm) {
            this.historyId = historyId;
            this.measureId = measureId;
            this.changeTypeCode = changeTypeCode;
            this.levelCode = levelCode;
            this.fromNodeModuleId = fromNodeModuleId;
            this.toNodeModuleId = toNodeModuleId;
            this.changedLevel = changedLevel;
            this.changedModule = changedModule;
            this.changedStatus = changedStatus;
            this.statusCode = statusCode;
            this.regDtm = regDtm;
        }

        public Long getHistoryId() { return historyId; }
        public Long getMeasureId() { return measureId; }
        public String getChangeTypeCode() { return changeTypeCode; }
        public String getLevelCode() { return levelCode; }
        public Long getFromNodeModuleId() { return fromNodeModuleId; }
        public Long getToNodeModuleId() { return toNodeModuleId; }
        public Boolean getChangedLevel() { return changedLevel; }
        public Boolean getChangedModule() { return changedModule; }
        public Boolean getChangedStatus() { return changedStatus; }
        public String getStatusCode() { return statusCode; }
        public LocalDateTime getRegDtm() { return regDtm; }
    }
}
