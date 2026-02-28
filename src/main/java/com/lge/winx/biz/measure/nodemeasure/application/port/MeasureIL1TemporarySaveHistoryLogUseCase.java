package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTemporarySaveHistoryLogCommand;

/**
 * IL2에서 IL1 임시저장 시 measure 4개 필드(frequency, customized, description, assumption)가 변경된 경우,
 * measure_history·measure_log에 변경 이력을 기록하기 위한 UseCase.
 * <p>호출 측에서 이미 measure 테이블을 업데이트한 뒤 호출하므로, 구현체에서는 기존 measure와 비교하지 않고
 * 전달된 Command 기준으로 이력만 저장한다.</p>
 */
public interface MeasureIL1TemporarySaveHistoryLogUseCase {

    /**
     * 임시저장으로 변경된 measure 필드에 대한 이력을 measure_history, measure_log에 기록한다.
     *
     * @param command 변경된 필드 정보 및 새 값 (호출 전 measure 이미 반영된 상태)
     */
    void recordTemporarySaveChange(MeasureTemporarySaveHistoryLogCommand command);
}
