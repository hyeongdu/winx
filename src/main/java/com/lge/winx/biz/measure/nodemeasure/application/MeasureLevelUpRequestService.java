package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.shared.persistence.port.MeasureLevelUpPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 레벨 상승 요청 UseCase 구현.
 * toMeasureLevelCode(01~04)에 따라 여기서 분기 후 Port 호출 (레벨 반영 / 02 시 IMPLEMENTATION 데이터 입력 요청).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureLevelUpRequestService implements MeasureLevelUpRequestUseCase {

    private final MeasureLevelUpPort measureLevelUpPort;

    @Override
    public void requestLevelUp(Long nodeMeasureId, String toMeasureLevelCode) {
        MeasureLevelCode levelCode = parseLevelCode(toMeasureLevelCode);
        String code = levelCode.getCode();

        switch (levelCode) {
            case IL1 -> measureLevelUpPort.requestLevelUp(nodeMeasureId, code);  // 00→01, Adapter에서 measure_status_code=START 반영
            case IL2 -> {
                measureLevelUpPort.requestLevelUp(nodeMeasureId, code);
                measureLevelUpPort.requestImplementationDataInput(nodeMeasureId);
            }
            case IL3 -> measureLevelUpPort.requestLevelUp(nodeMeasureId, code);
            case IL4 -> measureLevelUpPort.requestLevelUp(nodeMeasureId, code);
            case IL0 -> {
                log.error("레벨 상승 요청 불가: IL0은 상향 대상 아님 nodeMeasureId={} toMeasureLevelCode={}", nodeMeasureId, toMeasureLevelCode);
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }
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
