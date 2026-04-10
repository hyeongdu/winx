package com.lge.winx.biz.measure.actfcsnap.application;

import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotSaveUseCase;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastSnapshotSourceQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
// 연간 Forecast 스냅샷을 캡처 시점 기준으로 재생성/저장하는 서비스
public class MeasureAnnualForecastSnapshotSaveService implements MeasureAnnualForecastSnapshotSaveUseCase {

    private static final int AMOUNT_SCALE = 2;

    // 스냅샷 생성 대상 원천(집계) 데이터 조회 포트
    private final MeasureAnnualForecastSnapshotSourceQueryPort measureAnnualForecastSnapshotSourceQueryPort;
    // 스냅샷 삭제/저장을 수행하는 커맨드 포트
    private final MeasureAnnualForecastCommandPort measureAnnualForecastCommandPort;
    // 월별 환율 조회 유스케이스
    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;

    @Override
    // 동일 캡처 시점 데이터는 교체(삭제 후 재적재) 방식으로 저장한다.
    public long save(Long businessId, Integer captureYear, Integer captureMonth) {
        String formattedCaptureYear = String.valueOf(captureYear);
        String formattedCaptureMonth = formatMonth(captureMonth);
        String targetYear = formattedCaptureYear;
        String regId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();

        log.info("[AnnualForecastSnapshot] 스냅샷 저장 시작 - businessId={}, captureYear={}, captureMonth={}, regId={}",
                businessId, captureYear, captureMonth, regId);

        // target year 기준으로 snapshot 원천 데이터를 집계 조회한다.
        List<MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow> sourceRows =
                measureAnnualForecastSnapshotSourceQueryPort.findSnapshotSourceRows(
                        businessId, Integer.parseInt(targetYear));

        log.info("[AnnualForecastSnapshot] 원천 데이터 조회 완료 - businessId={}, captureYear={}, sourceRowCount={}",
                businessId, captureYear, sourceRows.size());

        if (sourceRows.isEmpty()) {
            // 저장할 원천 데이터가 없으면 비즈니스 예외를 반환한다.
            log.info("[AnnualForecastSnapshot] 저장할 원천 데이터 없음 - businessId={}, captureYear={}", businessId, captureYear);
            throw new CustomApiException(
                    BaseErrorCode.MEASURE_ANNUAL_FORECAST_SOURCE_NOT_FOUND,
                    "저장할 forecast 원천 데이터가 없습니다.");
        }

        // 같은 캡처/타깃 조건의 기존 스냅샷은 전부 삭제한다.
        int removedExisting = measureAnnualForecastCommandPort.deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId, formattedCaptureYear, formattedCaptureMonth, targetYear);
        log.info("[AnnualForecastSnapshot] 기존 스냅샷 삭제 완료 - businessId={}, captureYear={}, captureMonth={}, removedRows={}",
                businessId, formattedCaptureYear, formattedCaptureMonth, removedExisting);

        // 원천 row 를 스냅샷 엔티티로 변환해 일괄 저장 리스트를 구성한다.
        List<MeasureAnnualForecast> newRows = new ArrayList<>();
        Map<String, ExchangeRateByYearResponse> fxCache = new HashMap<>();
        for (MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow : sourceRows) {
            if (MeasureLevelCode.isIl0OrIl1(sourceRow.getMeasureLevelCode())) {
                // IL0/IL1은 KRW 단일 행만 저장하며 금액은 null 처리
                newRows.add(buildSnapshot(
                        sourceRow, formattedCaptureYear, formattedCaptureMonth, targetYear, CurrencyCode.KRW.getCode(),
                        null, true, regId, now));
                continue;
            }

            // IL2+ : 원 통화 + 나머지 통화(환율 변환) 각 1행씩 저장
            CurrencyCode fromCurrency = resolveSupportedCurrency(sourceRow.getCurrencyCode());
            for (CurrencyCode targetCurrency : CurrencyCode.values()) {
                if (fromCurrency == targetCurrency) {
                    // 원 통화는 환율 변환 없이 원본 금액 그대로 저장
                    newRows.add(buildSnapshot(
                            sourceRow, formattedCaptureYear, formattedCaptureMonth, targetYear, targetCurrency.getCode(),
                            null, false, regId, now));
                    continue;
                }
                String fxKey = fromCurrency.getCode() + "->" + targetCurrency.getCode();
                // 동일 통화 쌍 환율은 캐시에서 재사용해 API 중복 호출을 방지한다.
                boolean cacheHit = fxCache.containsKey(fxKey);
                ExchangeRateByYearResponse fxByYear = fxCache.computeIfAbsent(
                        fxKey, key -> requireMonthlyFxRates(businessId, captureYear, fromCurrency, targetCurrency));
                log.info("[AnnualForecastSnapshot] 환율 조회 - fxKey={}, cacheHit={}", fxKey, cacheHit);
                newRows.add(buildSnapshot(
                        sourceRow, formattedCaptureYear, formattedCaptureMonth, targetYear, targetCurrency.getCode(),
                        fxByYear, false, regId, now));
            }
        }

        measureAnnualForecastCommandPort.saveAll(newRows);
        log.info("[AnnualForecastSnapshot] 스냅샷 저장 완료 - businessId={}, captureYear={}, captureMonth={}, savedCount={}",
                businessId, formattedCaptureYear, formattedCaptureMonth, newRows.size());
        return newRows.size();
    }

    // 원천 데이터 1건을 통화별 스냅샷 엔티티로 매핑한다.
    private MeasureAnnualForecast buildSnapshot(
            MeasureAnnualForecastSnapshotSourceQueryPort.SnapshotSourceRow sourceRow,
            String captureYear,
            String captureMonth,
            String targetYear,
            String targetCurrencyCode,
            ExchangeRateByYearResponse fxByYear,
            boolean clearAmounts,
            String regId,
            LocalDateTime now) {
        MeasureAnnualForecast entity = new MeasureAnnualForecast();
        // MeasureAnnualForecast 테이블 한 row에 필요한 식별자/메타/월별 금액을 채운다.
        entity.setNodeBusinessId(sourceRow.getNodeBusinessId());
        entity.setNodeModuleId(sourceRow.getNodeModuleId());
        entity.setNodeWorkstreamId(sourceRow.getNodeWorkstreamId());
        entity.setNodeProjectId(sourceRow.getNodeProjectId());
        entity.setNodeInitiativeId(sourceRow.getNodeInitiativeId());
        entity.setNodeMeasureId(sourceRow.getNodeMeasureId());
        entity.setCaptureForecastYear(captureYear);
        entity.setCaptureForecastMonth(captureMonth);
        entity.setMeasureStatusCode(sourceRow.getMeasureStatusCode());
        entity.setMeasureLevelCode(sourceRow.getMeasureLevelCode());
        entity.setTargetYear(targetYear);
        entity.setCurrencyCode(targetCurrencyCode);
        if (clearAmounts) {
            entity.setTotalAmountJan(null);
            entity.setTotalAmountFeb(null);
            entity.setTotalAmountMar(null);
            entity.setTotalAmountApr(null);
            entity.setTotalAmountMay(null);
            entity.setTotalAmountJun(null);
            entity.setTotalAmountJul(null);
            entity.setTotalAmountAug(null);
            entity.setTotalAmountSep(null);
            entity.setTotalAmountOct(null);
            entity.setTotalAmountNov(null);
            entity.setTotalAmountDec(null);
            entity.setRegId(regId);
            entity.setRegDtm(now);
            return entity;
        }
        entity.setTotalAmountJan(convert(sourceRow.getTotalAmountJan(), fxByYear != null ? fxByYear.getJan() : null));
        entity.setTotalAmountFeb(convert(sourceRow.getTotalAmountFeb(), fxByYear != null ? fxByYear.getFeb() : null));
        entity.setTotalAmountMar(convert(sourceRow.getTotalAmountMar(), fxByYear != null ? fxByYear.getMar() : null));
        entity.setTotalAmountApr(convert(sourceRow.getTotalAmountApr(), fxByYear != null ? fxByYear.getApr() : null));
        entity.setTotalAmountMay(convert(sourceRow.getTotalAmountMay(), fxByYear != null ? fxByYear.getMay() : null));
        entity.setTotalAmountJun(convert(sourceRow.getTotalAmountJun(), fxByYear != null ? fxByYear.getJun() : null));
        entity.setTotalAmountJul(convert(sourceRow.getTotalAmountJul(), fxByYear != null ? fxByYear.getJul() : null));
        entity.setTotalAmountAug(convert(sourceRow.getTotalAmountAug(), fxByYear != null ? fxByYear.getAug() : null));
        entity.setTotalAmountSep(convert(sourceRow.getTotalAmountSep(), fxByYear != null ? fxByYear.getSep() : null));
        entity.setTotalAmountOct(convert(sourceRow.getTotalAmountOct(), fxByYear != null ? fxByYear.getOct() : null));
        entity.setTotalAmountNov(convert(sourceRow.getTotalAmountNov(), fxByYear != null ? fxByYear.getNov() : null));
        entity.setTotalAmountDec(convert(sourceRow.getTotalAmountDec(), fxByYear != null ? fxByYear.getDec() : null));
        entity.setRegId(regId);
        entity.setRegDtm(now);
        return entity;
    }

    private CurrencyCode resolveSupportedCurrency(String currencyCode) {
        try {
            CurrencyCode resolved = CurrencyCode.fromCode(currencyCode);
            if (resolved == null) {
                throw new CustomApiException(
                        BaseErrorCode.INVALID_REQUEST,
                        "Measure 통화 코드가 비어 있거나 올바르지 않습니다.");
            }
            return resolved;
        } catch (IllegalArgumentException ex) {
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    "스냅샷에 지원하지 않는 통화 코드입니다: " + currencyCode);
        }
    }

    private ExchangeRateByYearResponse requireMonthlyFxRates(
            Long businessId, int captureYear, CurrencyCode fromCurrency, CurrencyCode toCurrency) {
        log.info("[AnnualForecastSnapshot] 월별 환율 API 호출 - businessId={}, captureYear={}, from={}, to={}",
                businessId, captureYear, fromCurrency.getCode(), toCurrency.getCode());

        ExchangeRateQueryResponse response = exchangeRateQueryUseCase.getExchangeRates(ExchangeRateQueryRequest.builder()
                .nodeBusinessId(businessId)
                .startYear(captureYear)
                .endYear(captureYear)
                .fromCurrency(fromCurrency)
                .toCurrency(toCurrency)
                .build());

        ExchangeRateByYearResponse row = response.getByYear().stream()
                .filter(r -> Integer.valueOf(captureYear).equals(r.getYear()))
                .findFirst()
                .orElseThrow(() -> {
                    // 해당 연도 환율 데이터 자체가 없는 경우
                    log.info("[AnnualForecastSnapshot] 환율 데이터 없음 - captureYear={}, from={}, to={}",
                            captureYear, fromCurrency.getCode(), toCurrency.getCode());
                    return new CustomApiException(
                            BaseErrorCode.EXCHANGE_RATE_YEAR_NOT_FOUND,
                            "캡처 연도에 대한 환율을 찾을 수 없습니다: " + captureYear);
                });

        if (!hasAllMonthlyRates(row)) {
            // 12개월 중 일부 월 환율이 누락된 경우
            log.info("[AnnualForecastSnapshot] 월별 환율 누락 - captureYear={}, from={}, to={}",
                    captureYear, fromCurrency.getCode(), toCurrency.getCode());
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    "월별 환율이 누락되었습니다: " + fromCurrency.getCode() + " → " + toCurrency.getCode());
        }
        return row;
    }

    private static boolean hasAllMonthlyRates(ExchangeRateByYearResponse row) {
        return row.getJan() != null
                && row.getFeb() != null
                && row.getMar() != null
                && row.getApr() != null
                && row.getMay() != null
                && row.getJun() != null
                && row.getJul() != null
                && row.getAug() != null
                && row.getSep() != null
                && row.getOct() != null
                && row.getNov() != null
                && row.getDec() != null;
    }

    private BigDecimal convert(BigDecimal amount, BigDecimal fxRate) {
        if (amount == null) {
            return null;
        }
        if (fxRate == null) {
            return amount;
        }
        return amount.multiply(fxRate).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    // DB 저장/조회 포맷에 맞춰 월 값을 두 자리 문자열(01~12)로 변환한다.
    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
