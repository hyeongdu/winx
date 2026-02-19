package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface DashboardMeasureQueryPort {

    /**
     * Snapshot potential 합계를 반환한다. 결과는 null이 아닌 BigDecimal(미존재 시 0)이다.
     */
    BigDecimal sumSnapshotPotential(Long businessId, int year);

    /**
     * Snapshot potential 합계를 owner 기준으로 반환한다. 결과는 null이 아닌 BigDecimal(미존재 시 0)이다.
     */
    BigDecimal sumSnapshotPotentialByOwner(Long businessId, int year, Long ownerId);

    /**
     * Module target 합계를 반환한다. 결과는 null이 아닌 BigDecimal(미존재 시 0)이다.
     */
    BigDecimal sumModuleTarget(Long businessId, int year);

    long countSnapshotMeasures(Long businessId, int year);

    long countSnapshotMeasuresByOwner(Long businessId, int year, Long ownerId);

    long countMonthlySubmittedMeasures(Long businessId, int year, int month);

    List<LevelCountRow> findSnapshotLevelCounts(Long businessId, int year);

    List<ModuleCountRow> findSnapshotModuleCounts(Long businessId, int year);

    List<MomHistoryEventRow> findMomHistoryEvents(Long businessId, int year, LocalDateTime from, LocalDateTime to);

    Map<Long, String> findLatestLevelBefore(
            Long businessId, int year, LocalDateTime before, List<Long> measureIds);

    Map<Long, Long> findModuleIdsByMeasureIds(List<Long> measureIds);

    Map<Long, String> findModuleNamesByIds(List<Long> moduleIds);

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

    final class ModuleCountRow {
        private final Long moduleId;
        private final String moduleName;
        private final long count;

        public ModuleCountRow(Long moduleId, String moduleName, long count) {
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.count = count;
        }

        public Long getModuleId() {
            return moduleId;
        }

        public String getModuleName() {
            return moduleName;
        }

        public long getCount() {
            return count;
        }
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

        public Long getHistoryId() {
            return historyId;
        }

        public Long getMeasureId() {
            return measureId;
        }

        public String getChangeTypeCode() {
            return changeTypeCode;
        }

        public String getLevelCode() {
            return levelCode;
        }

        public Long getFromNodeModuleId() {
            return fromNodeModuleId;
        }

        public Long getToNodeModuleId() {
            return toNodeModuleId;
        }

        public Boolean getChangedLevel() {
            return changedLevel;
        }

        public Boolean getChangedModule() {
            return changedModule;
        }

        public Boolean getChangedStatus() {
            return changedStatus;
        }

        public String getStatusCode() {
            return statusCode;
        }

        public LocalDateTime getRegDtm() {
            return regDtm;
        }
    }
}
