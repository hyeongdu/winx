package com.lge.winx.biz.measure.measurelog.application;

import com.lge.winx.biz.measure.measurelog.application.converter.measure.MeasureInfoCreateHistoryConverter;
import com.lge.winx.biz.measure.measurelog.application.converter.measure.MeasureLevelChangedHistoryConverter;
import com.lge.winx.biz.measure.measurelog.application.converter.measure.MeasureStatusChangeHistoryConverter;
import com.lge.winx.biz.measure.measurelog.application.converter.measure.MeasureCreateHistoryConverter;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.measurelog.domain.UnifiedMeasureLogType;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureUnifiedLogOrchestrator implements MeasureUnifiedLogUseCase {

    // node_measure 원본 조회
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    // node_measure_history 저장
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    // measure_log 저장
    private final MeasureLogCommandPort measureLogCommandPort;
    private final MeasureCreateHistoryConverter measureCreateHistoryConverter;
    // v0(initial info create) 변환기
    private final MeasureInfoCreateHistoryConverter measureInfoCreateHistoryConverter;
    /** Measure create(01): history + measure_log 동시 저장 (생성 직후용) */
    @Override
    public Long createMeasureLog(Long nodeMeasureId, Long moduleId, String requesterId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryCreateCommand command = measureCreateHistoryConverter.convert(measure, moduleId);
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.MEASURE_CREATE, requesterId);
    }

    /** Measure create(01): history만 저장 (생성 직후용) */
    @Override
    public Long createMeasureHistoryOnly(Long nodeMeasureId, Long moduleId, String requesterId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryCreateCommand command = measureCreateHistoryConverter.convert(measure, moduleId);
        return nodeMeasureHistoryCommandPort.save(command, getRequesterId(requesterId));
    }

    // 상태 변경 변환기
    private final MeasureStatusChangeHistoryConverter measureStatusChangeHistoryConverter;
    // 레벨 변경 변환기
    private final MeasureLevelChangedHistoryConverter measureLevelChangedHistoryConverter;
    // 버전 채번용 조회 포트
    private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;

    /** Measure info create(07): history + measure_log 동시 저장 */
    @Override
    public Long createMeasureInfoLog(Long nodeMeasureId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryCreateCommand command = measureInfoCreateHistoryConverter.convert(measure);
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.MEASURE_INFO_CREATE);
    }

    /** Measure info create(07): history만 저장 */
    @Override
    public Long createMeasureInfoHistoryOnly(Long nodeMeasureId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryCreateCommand command = measureInfoCreateHistoryConverter.convert(measure);
        return nodeMeasureHistoryCommandPort.save(command, getRequesterId());
    }

    /** Measure status change(05): history + measure_log 동시 저장 */
    @Override
    public Long changeMeasureStatusLog(Long nodeMeasureId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryChangeCommand command = measureStatusChangeHistoryConverter.convert(measure);
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.MEASURE_CHANGE_STATUS);
    }

    /** Measure status change(05): history만 저장 */
    @Override
    public Long changeMeasureStatusHistoryOnly(Long nodeMeasureId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryChangeCommand command = measureStatusChangeHistoryConverter.convert(measure);
        return nodeMeasureHistoryCommandPort.saveChangeRecord(command, getRequesterId());
    }

    /** Level changed(06): history + measure_log 동시 저장 */
    @Override
    public Long levelChangedLog(Long nodeMeasureId, String changedMeasureLevelCode) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryChangeCommand command = measureLevelChangedHistoryConverter.convert(measure, changedMeasureLevelCode);
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.LEVEL_CHANGED);
    }

    /** Level changed(06): history만 저장 */
    @Override
    public Long levelChangedHistoryOnly(Long nodeMeasureId, String changedMeasureLevelCode) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        NodeMeasureHistoryChangeCommand command = measureLevelChangedHistoryConverter.convert(measure, changedMeasureLevelCode);
        return nodeMeasureHistoryCommandPort.saveChangeRecord(command, getRequesterId());
    }

    /** Measure update info(02): version 관리 + history/log 동시 저장 */
    @Override
    public Long updateMeasureInfoLogWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command) {
        // 기존 호출 호환: requesterId 미지정 시 컨텍스트 값 사용
        return updateMeasureInfoLogWithVersion(nodeMeasureId, command, null);
    }

    /** Measure update info(02): version 관리 + history/log 동시 저장 (requesterId 명시) */
    @Override
    public Long updateMeasureInfoLogWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        // 버전 증가가 필요한 경로: max(version)+1
        command.setVersion(nextVersion(nodeMeasureId));
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.MEASURE_UPDATE_INFO, requesterId);
    }

    /** Measure update info(02): version 미관리 + history/log 동시 저장 */
    @Override
    public Long updateMeasureInfoLogWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command) {
        // 기존 호출 호환: requesterId 미지정 시 컨텍스트 값 사용
        return updateMeasureInfoLogWithoutVersion(nodeMeasureId, command, null);
    }

    /** Measure update info(02): version 미관리 + history/log 동시 저장 (requesterId 명시) */
    @Override
    public Long updateMeasureInfoLogWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId) {
        NodeMeasure measure = getNodeMeasure(nodeMeasureId);
        // 버전 미관리 경로는 null 고정
        command.setVersion(null);
        return saveHistoryAndLog(measure, command, UnifiedMeasureLogType.MEASURE_UPDATE_INFO, requesterId);
    }

    /** Measure update info(02): version 관리 + history만 저장 */
    @Override
    public Long updateMeasureInfoHistoryOnlyWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command) {
        // 기존 호출 호환: requesterId 미지정 시 컨텍스트 값 사용
        return updateMeasureInfoHistoryOnlyWithVersion(nodeMeasureId, command, null);
    }

    /** Measure update info(02): version 관리 + history만 저장 (requesterId 명시) */
    @Override
    public Long updateMeasureInfoHistoryOnlyWithVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId) {
        // 버전 증가가 필요한 경로: max(version)+1
        command.setVersion(nextVersion(nodeMeasureId));
        return nodeMeasureHistoryCommandPort.saveChangeRecord(command, getRequesterId(requesterId));
    }

    /** Measure update info(02): version 미관리 + history만 저장 */
    @Override
    public Long updateMeasureInfoHistoryOnlyWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command) {
        // 기존 호출 호환: requesterId 미지정 시 컨텍스트 값 사용
        return updateMeasureInfoHistoryOnlyWithoutVersion(nodeMeasureId, command, null);
    }

    /** Measure update info(02): version 미관리 + history만 저장 (requesterId 명시) */
    @Override
    public Long updateMeasureInfoHistoryOnlyWithoutVersion(Long nodeMeasureId, NodeMeasureHistoryChangeCommand command, String requesterId) {
        // 버전 미관리 경로는 null 고정
        command.setVersion(null);
        return nodeMeasureHistoryCommandPort.saveChangeRecord(command, getRequesterId(requesterId));
    }

    /** create command 기반 공통 저장: history 저장 후 같은 트랜잭션에서 measure_log 저장 */
    private Long saveHistoryAndLog(NodeMeasure measure, NodeMeasureHistoryCreateCommand command, UnifiedMeasureLogType logType) {
        String requesterId = getRequesterId();
        Long historyId = nodeMeasureHistoryCommandPort.save(command, requesterId);
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                logType.getTargetCode().getCode(),
                logType.getTypeCode().getCode(),
                historyId,
                command.getVersion());
        return historyId;
    }

    /** create command 기반 공통 저장(요청자 지정): 생성 API에서 requester 명시가 필요할 때 사용 */
    private Long saveHistoryAndLog(NodeMeasure measure, NodeMeasureHistoryCreateCommand command,
                                   UnifiedMeasureLogType logType, String requestedBy) {
        String requesterId = getRequesterId(requestedBy);
        Long historyId = nodeMeasureHistoryCommandPort.save(command, requesterId);
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                logType.getTargetCode().getCode(),
                logType.getTypeCode().getCode(),
                historyId,
                command.getVersion());
        return historyId;
    }

    /** change command 기반 공통 저장: history 저장 후 같은 트랜잭션에서 measure_log 저장 */
    private Long saveHistoryAndLog(NodeMeasure measure, NodeMeasureHistoryChangeCommand command, UnifiedMeasureLogType logType) {
        String requesterId = getRequesterId();
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(command, requesterId);
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                logType.getTargetCode().getCode(),
                logType.getTypeCode().getCode(),
                historyId,
                command.getVersion());
        return historyId;
    }

    /** change command 기반 공통 저장(요청자 지정): 배치/외부 호출에서 requester 명시가 필요할 때 사용 */
    private Long saveHistoryAndLog(NodeMeasure measure, NodeMeasureHistoryChangeCommand command,
                                   UnifiedMeasureLogType logType, String requestedBy) {
        String requesterId = getRequesterId(requestedBy);
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(command, requesterId);
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                logType.getTargetCode().getCode(),
                logType.getTypeCode().getCode(),
                historyId,
                command.getVersion());
        return historyId;
    }

    /** 공통 조회: 없으면 표준 예외 반환 */
    private NodeMeasure getNodeMeasure(Long nodeMeasureId) {
        return nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
    }

    /** 요청 컨텍스트에서 사용자 ID 추출. 실패/빈값은 SYSTEM 계정으로 대체 */
    private String getRequesterId() {
        try {
            String requesterId = ContextInfoUtil.getContextUser().id();
            return requesterId == null || requesterId.isBlank() ? SystemConstant.SYSTEM_ID : requesterId;
        } catch (Exception e) {
            return SystemConstant.SYSTEM_ID;
        }
    }

    /** 명시된 requester가 있으면 우선 사용, 없으면 컨텍스트에서 조회 */
    private String getRequesterId(String requestedBy) {
        if (requestedBy != null && !requestedBy.isBlank()) {
            return requestedBy;
        }
        return getRequesterId();
    }

    /** node_measure 단위 version 채번: max(version)+1, 이력이 없으면 0 */
    private Integer nextVersion(Long nodeMeasureId) {
        return nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(nodeMeasureId)
                .map(v -> v + 1)
                .orElse(0);
    }
}
