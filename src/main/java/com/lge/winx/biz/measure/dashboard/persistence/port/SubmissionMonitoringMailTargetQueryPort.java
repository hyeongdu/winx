package com.lge.winx.biz.measure.dashboard.persistence.port;

import java.util.List;

public interface SubmissionMonitoringMailTargetQueryPort {

    List<SubmissionMonitoringMailTargetRow> findMailTargets(Long businessId, List<Long> nodeMeasureIds, int year, int month);

    final class SubmissionMonitoringMailTargetRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final Boolean active;
        private final Long ownerUserId;
        private final String ownerEmail;
        private final String pmoEmail;
        private final String moduleLeaderEmail;
        private final String moduleControllerEmail;
        private final boolean submitted;

        public SubmissionMonitoringMailTargetRow(
                Long nodeMeasureId,
                String trackingId,
                Boolean active,
                Long ownerUserId,
                String ownerEmail,
                String pmoEmail,
                String moduleLeaderEmail,
                String moduleControllerEmail,
                boolean submitted) {
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.active = active;
            this.ownerUserId = ownerUserId;
            this.ownerEmail = ownerEmail;
            this.pmoEmail = pmoEmail;
            this.moduleLeaderEmail = moduleLeaderEmail;
            this.moduleControllerEmail = moduleControllerEmail;
            this.submitted = submitted;
        }

        public Long getNodeMeasureId() { return nodeMeasureId; }

        public String getTrackingId() { return trackingId; }

        public Boolean getActive() { return active; }

        public Long getOwnerUserId() { return ownerUserId; }

        public String getOwnerEmail() { return ownerEmail; }

        public String getPmoEmail() { return pmoEmail; }

        public String getModuleLeaderEmail() { return moduleLeaderEmail; }

        public String getModuleControllerEmail() { return moduleControllerEmail; }

        public boolean isSubmitted() { return submitted; }
    }
}
