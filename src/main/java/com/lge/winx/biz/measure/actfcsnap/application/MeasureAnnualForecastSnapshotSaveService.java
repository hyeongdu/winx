package com.lge.winx.biz.measure.actfcsnap.application;

import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
// 연간 Forecast 스냅샷을 캡처 시점 기준으로 재생성/저장하는 서비스
public class MeasureAnnualForecastSnapshotSaveService implements MeasureAnnualForecastSnapshotSaveUseCase {

    // 스냅샷 생성 대상 원천(집계) 데이터 조회 포트
    private final MeasureAnnualForecastSnapshotSourceQueryPort measureAnnualForecastSnapshotSourceQueryPort;
    // 스냅샷 삭제/저장을 수행하는 커맨드 포트
    private final MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;

    @Override
    // 동일 캡처 시점 데이터는 교체(삭제 후 재적재) 방식으로 저장한다.
    public long save(Long businessId, Integer captureYear, Integer captureMonth) {
        String formattedCaptureYear = String.valueOf(captureYear);
        String formattedCaptureMonth = formatMonth(captureMonth);
        String targetYear = currentTargetYear();
        String regId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();

        // target year 기준으로 snapshot 원천 데이터를 집계 조회한다.
        List<MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow> sourceRows =
                measureAnnualForecastSnapshotSourceQueryPort.findSnapshotSourceRows(
                        businessId, Integer.parseInt(targetYear));

        if (sourceRows.isEmpty()) {
            // 저장할 원천 데이터가 없으면 비즈니스 예외를 반환한다.
            throw new CustomApiException(
                    BaseErrorCode.MEASURE_ANNUAL_FORECAST_SOURCE_NOT_FOUND,
                    "저장할 forecast 원천 데이터가 없습니다.");
        }

        // 같은 캡처/타깃 조건의 기존 스냅샷은 전부 삭제한다.
        measureAnnualForecastCommandPort.deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear);

        // 원천 row 를 스냅샷 엔티티로 변환해 일괄 저장 리스트를 구성한다.
        List<MeasureAnnualForecast> newRows = new ArrayList<>();
        for (MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow : sourceRows) {
            MeasureAnnualForecast entity = new MeasureAnnualForecast();
            applySnapshot(entity, sourceRow, formattedCaptureYear, formattedCaptureMonth, targetYear, regId, now);
            newRows.add(entity);
        }

        measureAnnualForecastCommandPort.saveAll(newRows);
        return sourceRows.size();
    }

    // 원천 데이터 1건을 스냅샷 엔티티 1건으로 매핑한다.
    private void applySnapshot(
            MeasureAnnualForecast entity,
            MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow,
            String captureYear,
            String captureMonth,
            String targetYear,
            String regId,
            LocalDateTime now) {
        // MeasureAnnualForecast 테이블 한 row에 필요한 식별자/메타/월별 금액을 채운다.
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

    // target year 는 현재 시스템 연도(AppClock)로 계산한다.
    private String currentTargetYear() {
        return String.valueOf(AppClock.nowDateTime().getYear());
    }

    // DB 저장/조회 포맷에 맞춰 월 값을 두 자리 문자열(01~12)로 변환한다.
    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
