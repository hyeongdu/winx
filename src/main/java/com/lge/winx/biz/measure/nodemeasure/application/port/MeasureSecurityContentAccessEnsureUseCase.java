package com.lge.winx.biz.measure.nodemeasure.application.port;

/**
 * 보안 Measure에 대해 현재 사용자의 데이터 열람 가능 여부를 검증한다 (타 서비스 진입용).
 * <p>
 * 비보안 Measure는 통과한다. 보안 Measure인데 Staffing·reader에 해당하지 않으면 {@link com.lge.winx.shared.code.BaseErrorCode#ACCESS_DENIED}.
 * Measure 없음·사업 불일치는 조회 UseCase와 동일하게 {@code MEASURE_NOT_FOUND} / {@code INVALID_REQUEST}.
 */
public interface MeasureSecurityContentAccessEnsureUseCase {

    /** 보안이고 열람 불가면 예외. 그 외는 no-op. */
    void ensureCurrentUserMayViewMeasureData(Long businessId, Long measureId);
}
