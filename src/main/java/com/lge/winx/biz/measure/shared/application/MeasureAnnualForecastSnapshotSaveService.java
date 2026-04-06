package com.lge.winx.biz.measure.shared.application;

import com.lge.winx.biz.measure.shared.application.port.MeasureAnnualForecastSnapshotSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MeasureAnnualForecastSnapshotSaveService implements MeasureAnnualForecastSnapshotSaveUseCase {

    private final MeasureAnnualForecastSnapshotSourceQueryPort measureAnnualForecastSnapshotSourceQueryPort;
    private final MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;
    private final MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;

    @Override
    public long save(Long businessId, Integer captureYear, Integer captureMonth) {
        String formattedCaptureYear = String.valueOf(captureYear);
        String formattedCaptureMonth = formatMonth(captureMonth);
        String targetYear = currentTargetYear();
        String regId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();

        // 현재 연도 기준으로 snapshot 원천 데이터를 다시 집계한다.
        List<MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow> sourceRows =
                measureAnnualForecastSnapshotSourceQueryPort.findSnapshotSourceRows(
                        businessId, Integer.parseInt(targetYear));

        if (sourceRows.isEmpty()) {
            throw new CustomApiException(
                    BaseErrorCode.MEASURE_ANNUAL_FORECAST_SOURCE_NOT_FOUND,
                    "저장할 forecast 원천 데이터가 없습니다.");
        }

        // 같은 캡쳐 시점 + 현재 targetYear 로 이미 저장된 snapshot 을 먼저 조회한다.
        List<MeasureAnnualForecast> existingRows =
                measureAnnualForecastQueryPort.findAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                        businessId, formattedCaptureYear, formattedCaptureMonth, targetYear);

        // nodeMeasureId 기준으로 기존 row 를 map 화해서 upsert 대상으로 사용한다.
        Map<Long, MeasureAnnualForecast> existingByMeasureId = new HashMap<>();
        for (MeasureAnnualForecast existing : existingRows) {
            existingByMeasureId.put(existing.getNodeMeasureId(), existing);
        }

        for (MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow : sourceRows) {
            // 기존 row 가 있으면 update, 없으면 신규 entity 를 만들어 insert 한다.
            MeasureAnnualForecast entity = existingByMeasureId.get(sourceRow.getNodeMeasureId());
            if (entity == null) {
                entity = new MeasureAnnualForecast();
            }
            applySnapshot(entity, sourceRow, formattedCaptureYear, formattedCaptureMonth, targetYear, regId, now);
            existingByMeasureId.put(sourceRow.getNodeMeasureId(), entity);
        }

        measureAnnualForecastCommandPort.saveAll(existingByMeasureId.values().stream().toList());
        return sourceRows.size();
    }

    private void applySnapshot(
            MeasureAnnualForecast entity,
            MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow,
            String captureYear,
            String captureMonth,
            String targetYear,
            String regId,
            LocalDateTime now) {
        // MeasureAnnualForecast 테이블 한 row 에 필요한 메타 정보와 월별 금액을 채운다.
        entity.setNodeBusinessId(sourceRow.getNodeBusinessId());
        entity.setNodeModuleId(sourceRow.getNodeModuleId());
        entity.setNodeWorkstreamId(sourceRow.getNodeWorkstreamId());
        entity.setNodeProjectId(sourceRow.getNodeProjectId());
        entity.setNodeInitiativeId(sourceRow.getNodeInitiativeId());
        entity.setNodeMeasureId(sourceRow.getNodeMeasureId());
        entity.setCaptureForecastYear(captureYear);
        entity.setCaptureForecastMonth(captureMonth);
        entity.setMeasureLevelCode(sourceRow.getMeasureLevelCode());
        entity.setTargetYear(targetYear);
        entity.setCurrencyCode(sourceRow.getCurrencyCode());
        entity.setTotalAmountJan(sourceRow.getTotalAmountJan());
        entity.setTotalAmountFeb(sourceRow.getTotalAmountFeb());
        entity.setTotalAmountMar(sourceRow.getTotalAmountMar());
        entity.setTotalAmountApr(sourceRow.getTotalAmountApr());
        entity.setTotalAmountMay(sourceRow.getTotalAmountMay());
        entity.setTotalAmountJun(sourceRow.getTotalAmountJun());
        entity.setTotalAmountJul(sourceRow.getTotalAmountJul());
        entity.setTotalAmountAug(sourceRow.getTotalAmountAug());
        entity.setTotalAmountSep(sourceRow.getTotalAmountSep());
        entity.setTotalAmountOct(sourceRow.getTotalAmountOct());
        entity.setTotalAmountNov(sourceRow.getTotalAmountNov());
        entity.setTotalAmountDec(sourceRow.getTotalAmountDec());
        entity.setRegId(regId);
        entity.setRegDtm(now);
    }

    private String currentTargetYear() {
        return String.valueOf(AppClock.nowDateTime().getYear());
    }

    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
