package com.lge.winx.biz.measure.actfcsnap.application;

import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotDeleteUseCase;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastQueryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureAnnualForecastSnapshotDeleteService implements MeasureAnnualForecastSnapshotDeleteUseCase {

    private final MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;
    private final MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;

    @Override
    public void delete(Long businessId, Integer captureYear, Integer captureMonth) {
        log.info("[AnnualForecastSnapshot] delete 요청(raw) businessId={}, captureYear={}, captureMonth={}",
                businessId, captureYear, captureMonth);

        String formattedCaptureYear = String.valueOf(captureYear);
        String formattedCaptureMonth = formatMonth(captureMonth);
        String targetYear = formattedCaptureYear;

        boolean existsBefore = measureAnnualForecastQueryPort.existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear);
        log.info(
                "[AnnualForecastSnapshot] delete 직전 exists 조회 nodeBusinessId={}, captureForecastYear={}, captureForecastMonth={}, targetYear={}, existsBefore={}",
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear, existsBefore);

        int removedRows = measureAnnualForecastCommandPort.deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear);

        log.info(
                "[AnnualForecastSnapshot] delete JPQL 완료 nodeBusinessId={}, captureForecastYear={}, captureForecastMonth={}, targetYear={}, removedRows={}",
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear, removedRows);

        if (removedRows == 0) {
            log.warn(
                    "[AnnualForecastSnapshot] 삭제된 행이 0건입니다. "
                            + "MeasureAnnualForecast 키(nodeBusinessId, captureForecastYear, captureForecastMonth, targetYear)가 요청과 일치하는지 확인하세요.");
        }
    }

    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
