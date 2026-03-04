package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.DashboardMeasuresResponse;
import com.lge.winx.fx.domain.enums.CurrencyCode;

/**
 * 사업부 메인 홈 대시보드의 공통 집계 위젯 조회 UseCase.
 * <p>
 * 반환 대상 위젯: totalPotentialActFc, totalMeasures, levelDonut, moduleDonut, myMeasures.
 * </p>
 */
public interface DashboardMeasuresQueryUseCase {

    /**
     * 공통 집계 위젯을 조회한다.
     *
     * @param businessId 사업 ID (필수)
     * @param year 조회 연도 (옵션, null이면 서비스에서 Asia/Seoul 현재연도 사용)
     * @return 공통 집계 응답 DTO
     */
    DashboardMeasuresResponse getCommonMeasures(Long businessId, Integer year, CurrencyCode currency);
}
