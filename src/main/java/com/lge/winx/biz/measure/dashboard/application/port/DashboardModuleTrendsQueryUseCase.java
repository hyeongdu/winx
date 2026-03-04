package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.ModuleTrendsResponse;
import com.lge.winx.fx.domain.enums.CurrencyCode;

/**
 * 사업부 메인 홈 대시보드의 모듈별 월간 트렌드 위젯 조회 UseCase.
 */
public interface DashboardModuleTrendsQueryUseCase {

    /**
     * 모듈별 Potential 트렌드를 조회한다.
     *
     * @param businessId 사업 ID (필수)
     * @param year 조회 연도 (옵션, null이면 서비스에서 Asia/Seoul 현재연도 사용)
     * @param months 조회 개월 수 (옵션, null이면 3, 허용 범위 1~12)
     * @return 모듈 트렌드 응답 DTO
     */
    ModuleTrendsResponse getModuleTrends(Long businessId, Integer year, Integer months, CurrencyCode currency);
}
