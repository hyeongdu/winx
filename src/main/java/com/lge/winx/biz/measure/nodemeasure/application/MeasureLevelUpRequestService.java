package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelChangeHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureVersionZeroSaveUseCase;
import com.lge.winx.biz.measure.potential.application.port.PotentialImplementationDataFromPlanUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureLevelUpPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.biz.measure.task.application.port.TaskImplementationDataFromPlanUseCase;
import lombok.RequiredArgsConstructor;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 레벨 상승 요청 UseCase 구현.
 * toMeasureLevelCode(01~04)에 따라 분기 후 Port 호출(레벨 반영). IL2(01→02) 시 IMPLEMENTATION 데이터 입력 요청은 Service에서 추가 처리.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureLevelUpRequestService implements MeasureLevelUpRequestUseCase {

    private final MeasureLevelUpPort measureLevelUpPort;
    private final MeasureStatusPort measureStatusPort;
    private final MeasureLevelChangeHistoryUseCase measureLevelChangeHistoryUseCase;
    private final MeasureStatusChangeHistoryUseCase measureStatusChangeHistoryUseCase;
    private final PotentialImplementationDataFromPlanUseCase potentialImplementationDataFromPlan;
    private final TaskImplementationDataFromPlanUseCase taskImplementationDataFromPlan;
    private final NodeMeasureVersionZeroSaveUseCase nodeMeasureVersionZeroSaveUseCase;

    @Override
    public void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode) {
        MeasureLevelCode levelCode = parseLevelCode(toMeasureLevelCode);
        String code = levelCode.getCode();
        switch (levelCode) {
            case IL1 -> {
                measureLevelUpPort.updateMeasureLevelCode(nodeMeasureId, code);
                measureLevelChangeHistoryUseCase.changeLevel(nodeMeasureId, code);
                measureStatusPort.updateMeasureStatusCode(nodeMeasureId, ComMeasureStatusCode.START.getCode());  // Ready -> START 전환
                measureStatusChangeHistoryUseCase.saveMeasureStatusChangeToHistory(nodeMeasureId);
            }
            case IL2 -> {
                measureLevelUpPort.updateMeasureLevelCode(nodeMeasureId, code);
                measureLevelChangeHistoryUseCase.changeLevel(nodeMeasureId, code);
                requestImplementationDataInput(nodeMeasureId);  // 01→02: Service에서 추가 처리
            }
            case IL3 -> {
                measureLevelUpPort.updateMeasureLevelCode(nodeMeasureId, code);
                measureLevelChangeHistoryUseCase.changeLevel(nodeMeasureId, code);
            }
            case IL4 -> {
                measureLevelUpPort.updateMeasureLevelCode(nodeMeasureId, code);
                measureLevelChangeHistoryUseCase.changeLevel(nodeMeasureId, code);
            }
            case IL0 -> {
                log.error("레벨 상승 요청 불가: IL0은 상향 대상 아님 nodeMeasureId={} toMeasureLevelCode={}", nodeMeasureId, toMeasureLevelCode);
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }
    }

    /**
     * 01→02 PLAN 승인 완료 시 measure에 IMPLEMENTATION 데이터 입력 요청.
     * 1,2. potential plan → potential → potential_history (v0), plan_detail → detail → detail_history (v0) — measure edit 등에서 재사용
     * 3. task_plan → measure_task 적재 후 {@link com.lge.winx.biz.measure.task.application.TaskImplementationDataFromPlanService}가
     *    before/after 스냅샷으로 {@code NodeMeasureTaskHistoryRecorder}에 일괄 이력(버전·measure_log 포함) 반영
     * 4. node_measure → node_measure_history (v0) — measure edit 등에서 재사용
     */
    private void requestImplementationDataInput(Long nodeMeasureId) {
        potentialImplementationDataFromPlan.copyFromPlan(nodeMeasureId);
        taskImplementationDataFromPlan.copyFromPlan(nodeMeasureId);
        nodeMeasureVersionZeroSaveUseCase.saveVersionZero(nodeMeasureId);
    }

    private static MeasureLevelCode parseLevelCode(String toMeasureLevelCode) {
        if (toMeasureLevelCode == null || toMeasureLevelCode.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        try {
            return MeasureLevelCode.fromCode(toMeasureLevelCode.trim());
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }
}
