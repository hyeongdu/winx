package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.util.List;

public interface SubmissionMonitoringMailTargetQueryPort {

    List<SubmissionMonitoringMailTargetRow> findMailTargets(Long businessId, List<Long> nodeMeasureIds, int year, int month);

    final class SubmissionMonitoringMailTargetRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final Boolean active;
        private final Long ownerUserId;
        private final Long pmoUserId;
        private final Long moduleLeaderUserId;
        private final Long moduleControllerUserId;
        private final boolean submitted;

        public SubmissionMonitoringMailTargetRow(
                Long nodeMeasureId,
                String trackingId,
                Boolean active,
                Long ownerUserId,
                Long pmoUserId,
                Long moduleLeaderUserId,
                Long moduleControllerUserId,
                boolean submitted) {
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.active = active;
            this.ownerUserId = ownerUserId;
            this.pmoUserId = pmoUserId;
            this.moduleLeaderUserId = moduleLeaderUserId;
            this.moduleControllerUserId = moduleControllerUserId;
            this.submitted = submitted;
        }

        public Long getNodeMeasureId() { return nodeMeasureId; }

        public String getTrackingId() { return trackingId; }

        public Boolean getActive() { return active; }

        public Long getOwnerUserId() { return ownerUserId; }

        public Long getPmoUserId() { return pmoUserId; }

        public Long getModuleLeaderUserId() { return moduleLeaderUserId; }

        public Long getModuleControllerUserId() { return moduleControllerUserId; }

        public boolean isSubmitted() { return submitted; }
    }
}
