package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Mass Upload — <b>Measure 그룹 1건</b>(Measure Upload 행 + 같은 키의 Task/Potential 묶음)의 적용 진입점.
 * <p><b>역할</b>: 상위({@link com.lge.winx.biz.measure.massupload.application.MassUploadApplyService})는
 * 검증에서 내려온 tracking 유무로 수정/등록만 넘기고, 여기서 레벨별로 어떤 프로세서를 탈지 결정한다.</p>
 * <p><b>공통 흐름</b>: IL0/IL1/IL2 프로세서 선택 → 시트 Measure 행을 DB에 반영
 * ({@link MassUploadMeasureSheetRowSyncService}) → 필요 시 {@code EntityManager#refresh} 포함 재조회 → 선택된 프로세서가 Task/Potential만 적용.</p>
 * <p><b>수정 경로</b>: UPDATE 전 DB {@code measure_level_code}로 프로세서를 고른 뒤 시트 동기화, 이어서 Task/Potential.</p>
 * <p><b>등록 경로</b>: CREATE 후 시트 Implementation Level로 프로세서 선택 → 임시필드·레벨·상태 반영 → 재조회 후 Task/Potential(IL0는 Task/Potential 없음).</p>
 * <p><b>IL3·IL4 등 비지원 레벨</b>: 이 서비스는 Mass Upload 적용을 IL2까지만 제공한다. 기존 행은 <b>Measure UPDATE도 하지 않고</b>
 * Task/Potential도 적용하지 않으며 경고만 남긴다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadMeasureGroupApplyCoordinator {

    private final MassUploadMeasureApplyService massUploadMeasureApplyService;
    private final MassUploadMeasureSheetRowSyncService massUploadMeasureSheetRowSyncService;
    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    /** 스프링이 주입하는 IL0/IL1/IL2 프로세서 목록 — {@link #indexLevelProcessors}에서 코드→빈 맵으로 고정 */
    private final List<MassUploadMeasureLevelGroupApplyProcessor> levelProcessors;

    /** {@link MassUploadMeasureLevelGroupApplyProcessor#supportedLevelCode()} → 구현체 (lookup 전용) */
    private Map<String, MassUploadMeasureLevelGroupApplyProcessor> processorByLevel;

    @PostConstruct
    void indexLevelProcessors() {
        // 동일 코드 빈이 둘 있으면 첫 번째만 유지(설정 오류 시 조기에 한쪽만 탄다)
        processorByLevel = levelProcessors.stream()
                .collect(Collectors.toMap(MassUploadMeasureLevelGroupApplyProcessor::supportedLevelCode, Function.identity(), (a, b) -> a));
    }

    /**
     * 기등록 Measure: 선조회한 {@code measure_level_code}로 프로세서를 고른 뒤, 시트 → Measure 동기화 후 Task/Potential.
     * IL3·IL4·레벨 공백 등 프로세서 없음 → <b>Measure UPDATE 없음</b>(IL2까지만 Mass Upload 적용). Task/Potential도 없음, 경고만.
     *
     * @param mapKey                 파서 map·검증 applied item과 맞춘 그룹 키(기존 행이면 보통 trackingId)
     * @param groupKeyToNodeMeasureId 응답용: 그룹 키 → 적용 후 {@code node_measure.id}
     */
    public void applyExistingMeasureGroup(Long nodeBusinessId, String mapKey, String trackingId,
                                          MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                          Map<String, Long> groupKeyToNodeMeasureId) {
        Optional<NodeMeasure> before = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (before.isEmpty()) {
            // 검증·맵에는 tracking이 있는데 DB에 없음(삭제·다른 사업 등) — 레벨 프로세서·시트 반영 생략
            log.warn("[MassUpload] existing measure not found (skipped, no update/task/potential) | key={} trackingId={}", mapKey, trackingId);
            return;
        }
        // UPDATE 전 DB measure_level_code로 IL0/IL1/IL2 프로세서 선택
        String levelCode = before.get().getMeasureLevelCode();
        MassUploadMeasureLevelGroupApplyProcessor processor = processorByLevel.get(levelCode);
        if (processor != null) {
            log.debug("[MassUpload] existing measure group | key={} trackingId={} level={}", mapKey, trackingId, levelCode);
            // sync 전 값 스냅샷 — JPA 1차 캐시로 인해 entity를 직접 넘기면 sync 후 before도 같이 변경됨
            NodeMeasure beforeSnapshot = snapshotMeasure(before.get());
            if (dto.getMeasureRow() == null) {
                if (mapKey != null && groupKeyToNodeMeasureId != null) {
                    groupKeyToNodeMeasureId.put(mapKey, before.get().getId());
                }
            } else {
                massUploadMeasureSheetRowSyncService.syncExistingMeasureSheet(
                        nodeBusinessId, mapKey, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId, levelCode);
            }
            // Measure 시트는 위에서 반영됨 — 여기서는 Task/Potential만. beforeSnapshot은 IL2 변경 감지 이력 기록에 사용
            processor.applyForExistingMeasure(nodeBusinessId, mapKey, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId, beforeSnapshot);
            return;
        }
        // IL3/IL4·레벨 미설정: Mass Upload는 IL0~IL2만 지원 — DB 행은 건드리지 않음(시트 반영·Task/Potential 모두 스킵)
        logWarnMassUploadNotApplicableForLevel("existing", mapKey, trackingId, levelCode);
    }

    /**
     * 신규 Measure: CREATE 후 시트 Implementation Level로 프로세서 선택 → 시트 동기화 → refresh → Task/Potential(IL0은 noop).
     *
     * @param mapKey                  파서 map 키(신규는 mapping code인 경우가 많음)
     * @param mappingCodeToTrackingId CREATE 성공 시 mapping code → 부여된 trackingId (API 응답·후속 매핑용)
     */
    public void applyNewMeasureGroup(Long nodeBusinessId, String mapKey, MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                     Map<String, Long> groupKeyToNodeMeasureId, Map<String, String> mappingCodeToTrackingId) {
        log.debug("[MassUpload] applying measure create | key={}", mapKey);
        String newTrackingId = massUploadMeasureApplyService.applyMeasureCreate(nodeBusinessId, mapKey, dto, updId, ctx, groupKeyToNodeMeasureId);
        if (newTrackingId == null) {
            // 이름 누락·오너 없음 등으로 create 자체가 스킵된 경우
            return;
        }
        // 응답/후속 API에서 mapping code → 실제 Measure ID(tracking)로 치환할 수 있게 ApplyResult 맵에 적재
        String mappingCode = MassUploadApplyCellSupport.cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE);
        if (mappingCode != null && !mappingCode.isBlank()) {
            mappingCodeToTrackingId.put(mappingCode.trim(), newTrackingId);
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(newTrackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            log.warn("[MassUpload] measure not found after create | key={} trackingId={}", mapKey, newTrackingId);
            return;
        }
        NodeMeasure measure = measureOpt.get();

        // 시트 Implementation Level로 프로세서 선택(검증 통과 행 기준)
        MeasureLevelCode sheetLevel = MassUploadApplyCellSupport.parseMeasureLevelCell(
                MassUploadApplyCellSupport.cell(dto.getMeasureRow(), MassUploadHeader.MEASURE_LEVEL));
        String levelCode = sheetLevel != null ? sheetLevel.getCode() : MeasureLevelCode.IL0.getCode();

        MassUploadMeasureLevelGroupApplyProcessor processor = processorByLevel.get(levelCode);
        if (processor == null) {
            logWarnMassUploadNotApplicableForLevel("afterCreate", mapKey, newTrackingId, levelCode);
            // IL3 등: 시트 반영에서 레벨 컬럼은 스킵되지만 임시필드·상태는 맞춤
            massUploadMeasureSheetRowSyncService.syncAfterNewMeasureCreate(measure, dto, ctx, updId);
            return;
        }

        log.debug("[MassUpload] new measure group | key={} trackingId={} level(sheet)={}", mapKey, newTrackingId, levelCode);

        massUploadMeasureSheetRowSyncService.syncAfterNewMeasureCreate(measure, dto, ctx, updId);

        // 동기화 직후 재조회 — 연도·레벨 등 Task/Potential가 참조하는 스냅샷
        measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessIdRefreshed(newTrackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            log.warn("[MassUpload] measure not found after sheet sync | key={} trackingId={}", mapKey, newTrackingId);
            return;
        }
        measure = measureOpt.get();

        processor.applyAfterNewMeasure(nodeBusinessId, mapKey, newTrackingId, measure, dto, ctx, updId);
    }

    /**
     * IL2 이력 비교용 — entity 참조 대신 비교 필드 값만 복사한 새 객체를 반환한다.
     * JPA 1차 캐시로 인해 entity를 직접 참조하면 {@link MassUploadMeasureSheetRowSyncService#syncExistingMeasureSheet}
     * 가 실행된 뒤 before 스냅샷도 같이 변경되어 {@link MassUploadIl2ExistingMeasureHistoryRecorder#record}
     * 가 항상 변경 없음으로 판단하는 문제를 방지한다.
     */
    private static NodeMeasure snapshotMeasure(NodeMeasure m) {
        NodeMeasure s = new NodeMeasure();
        s.setId(m.getId());
        s.setMeasureOwnerId(m.getMeasureOwnerId());
        s.setDescription(m.getDescription());
        s.setMeasureFrequencyCode(m.getMeasureFrequencyCode());
        s.setMeasureCustomizedCode(m.getMeasureCustomizedCode());
        s.setAssumptionOfMeasure(m.getAssumptionOfMeasure());
        return s;
    }

    /**
     * {@code measure_level_code} 가 IL0/IL1/IL2가 아닐 때(공백·IL3+): Mass Upload 적용 범위 밖임을 한 번에 남긴다.
     */
    private static void logWarnMassUploadNotApplicableForLevel(String phase, String mapKey, String trackingId, String levelCode) {
        if (levelCode == null || levelCode.isBlank()) {
            log.warn("[MassUpload] mass upload supports IL0~IL2 only — skipped ({}) | key={} trackingId={} measure_level_code=blank",
                    phase, mapKey, trackingId);
        } else {
            log.warn("[MassUpload] mass upload supports IL0~IL2 only — skipped ({}) | key={} trackingId={} measure_level_code={}",
                    phase, mapKey, trackingId, levelCode);
        }
    }
}
