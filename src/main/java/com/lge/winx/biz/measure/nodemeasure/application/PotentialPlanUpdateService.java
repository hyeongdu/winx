package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasurePotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasurePotentialSnapshotUpdater;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialPlanUpdateUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialPlanUpdateService implements PotentialPlanUpdateUseCase {

    private final NodeMeasurePotentialSnapshotUpdater potentialSnapshotUpdater;
    private final NodeMeasurePotentialHistoryRecorder potentialHistoryRecorder;

    @Override
    public void updatePotentialPlan(PotentialPlanUpdateCommand command) {
        String requesterId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();
        PotentialUpdateSnapshotResult snapshots = potentialSnapshotUpdater.updatePotential(command, requesterId);
        potentialHistoryRecorder.recordHistory(snapshots, requesterId, now);
    }
}
