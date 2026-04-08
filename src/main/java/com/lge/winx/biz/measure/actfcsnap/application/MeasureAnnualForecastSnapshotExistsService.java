package com.lge.winx.biz.measure.actfcsnap.application;

import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotExistsUseCase;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
// 연간 Forecast 스냅샷이 이미 생성되어 있는지 조회하는 애플리케이션 서비스
public class MeasureAnnualForecastSnapshotExistsService implements MeasureAnnualForecastSnapshotExistsUseCase {

    // 스냅샷 존재 여부 확인을 위한 조회 포트(영속 계층 인터페이스)
    private final MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;

    @Override
    // business/capture 시점 기준으로 스냅샷 존재 여부를 판단한다.
    public boolean exists(Long businessId, Integer captureYear, Integer captureMonth) {
        return measureAnnualForecastQueryPort.existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId,
                String.valueOf(captureYear),
                formatMonth(captureMonth),
                String.valueOf(captureYear));
    }

    // DB 조회 포맷에 맞춰 월 값을 두 자리 문자열(01~12)로 변환한다.
    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
