package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.measurelog.application.component.PotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NodeMeasurePotentialHistoryRecorder {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final PotentialHistoryRecorder potentialHistoryRecorder;

    public void recordHistory(PotentialUpdateSnapshotResult snapshots, String requesterId, LocalDateTime now) {
        if (snapshots == null || snapshots.getMeasureId() == null) {
            log.info("[measure-capture] POTENTIAL HISTORY SKIP reason=snapshotOrMeasureIdNull");
            return;
        }
        Long measureId = snapshots.getMeasureId();
        Map<Long, MeasurePotential> oldPot = snapshots.getOldPotentialById();
        Map<Long, MeasurePotential> newPot = snapshots.getNewPotentialById();
        int oldN = oldPot != null ? oldPot.size() : 0;
        int newN = newPot != null ? newPot.size() : 0;
        boolean hasDiff = snapshots.hasPotentialOrDetailChanges();
        log.info(
                "[measure-capture] POTENTIAL HISTORY measureId={} requesterId={} hasSnapshotDiff={} beforePotentialCount={} afterPotentialCount={}",
                measureId,
                requesterId,
                hasDiff,
                oldN,
                newN);
        if (!hasDiff) {
            log.info(
                    "[measure-capture] POTENTIAL HISTORY SKIP reason=noSnapshotDiff measureId={} requesterId={}",
                    measureId,
                    requesterId);
            return;
        }
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + measureId));
        int historyVersion = potentialHistoryRecorder.openVersion(measureId);
        int detailCaptureRows = 0;
        log.info(
                "[measure-capture] POTENTIAL HISTORY WRITE start measureId={} requesterId={} version={} afterPotentialKeyCount={}",
                measureId,
                requesterId,
                historyVersion,
                newN);

        for (Map.Entry<Long, MeasurePotential> e : snapshots.getNewPotentialById().entrySet()) {
            Long potentialId = e.getKey();
            MeasurePotential newPotential = e.getValue();
            MeasurePotential oldPotential = snapshots.getOldPotentialById().get(potentialId);
            // v0: 초기 스냅샷 — is_changed_* 전부 false. newPotential을 baseline으로 사용.
            MeasurePotential potentialBaseline = (historyVersion == 0) ? newPotential
                    : (oldPotential != null ? oldPotential : newPotential);
            // v0 제외, potential 자체가 신규인 경우(before-snapshot에 없음) → 헤더 is_changed_* true 처리
            boolean isPotentialNew = (historyVersion != 0) && (oldPotential == null);
            Map<Long, MeasurePotentialDetail> oldDetails = toDetailMap(
                    snapshots.getOldDetailsByPotentialId().get(potentialId));
            for (MeasurePotentialDetail newDetail : snapshots.getNewDetailsByPotentialId().getOrDefault(potentialId, List.of())) {
                MeasurePotentialDetail oldDetail = oldDetails.getOrDefault(newDetail.getId(), null);
                // v0: detail도 자기 자신을 baseline으로 사용 → is_changed=false
                MeasurePotentialDetail detailBaseline = (historyVersion == 0) ? newDetail : oldDetail;
                boolean isNew = (historyVersion != 0) && (oldDetail == null);
                potentialHistoryRecorder.recordFromDetail(
                        historyVersion,
                        potentialBaseline,
                        detailBaseline,
                        newDetail,
                        measure,
                        requesterId,
                        now,
                        isNew,
                        isPotentialNew);
                detailCaptureRows++;
            }
        }
        log.info(
                "[measure-capture] POTENTIAL HISTORY WRITE done measureId={} requesterId={} version={} detailHistoryRowsWritten={}",
                measureId,
                requesterId,
                historyVersion,
                detailCaptureRows);
    }

    private Map<Long, MeasurePotentialDetail> toDetailMap(List<MeasurePotentialDetail> details) {
        Map<Long, MeasurePotentialDetail> map = new LinkedHashMap<>();
        if (details == null) {
            return map;
        }
        for (MeasurePotentialDetail d : details) {
            if (d.getId() != null) {
                map.put(d.getId(), d);
            }
        }
        return map;
    }
}

