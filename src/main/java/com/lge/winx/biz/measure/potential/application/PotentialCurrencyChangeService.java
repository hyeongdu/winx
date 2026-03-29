package com.lge.winx.biz.measure.potential.application;

import com.lge.winx.biz.measure.measurelog.application.component.MeasurePotentialHistoryVersionResolver;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.potential.application.port.PotentialCurrencyChangeUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasurePotentialHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 통화 변경 시 measure_potential_detail 금액 환율 적용 후 업데이트 + 이력 관리.
 * plan_potential 처리는 {@link PotentialPlanCurrencyChangeService} 에서 담당.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialCurrencyChangeService implements PotentialCurrencyChangeUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
    private final MeasurePotentialHistoryVersionResolver measurePotentialHistoryVersionResolver;
    private final MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;
    private final MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;
    private final MeasurePotentialHistoryMapper measurePotentialHistoryMapper;
    private final MeasureLogCommandPort measureLogCommandPort;
    private final PotentialDataConvertWithFx potentialDataConvertWithFx;

    @Override
    public void applyCurrencyChange(Long nodeMeasureId, Long nodeBusinessId, CurrencyCode fromCurrency, CurrencyCode toCurrency) {
        // 1. 통화가 동일하면 변환 불필요 → early return
        if (fromCurrency == toCurrency) {
            return;
        }

        String regId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();

        // 2. measureLevelCode 조회 (MeasureLog 저장에 필요)
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));

        // 3. 해당 measure의 활성 potential 목록 조회
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (potentials.isEmpty()) {
            return;
        }

        // 4. potential detail 전체 bulk 조회 (N+1 방지)
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> allDetails = measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(potentialIds);
        if (allDetails.isEmpty()) {
            return;
        }

        // 5. detail → PotentialDetailAmounts 변환 후 convertList로 환율 일괄 적용
        //    (연도 구간·환율 조회는 convertList 내부에서 처리)
        List<PotentialDetailAmounts> inputAmounts = allDetails.stream()
                .map(PotentialCurrencyChangeService::toPotentialDetailAmounts)
                .toList();
        List<PotentialDetailAmounts> convertedAmounts = potentialDataConvertWithFx.convertList(
                inputAmounts, nodeBusinessId, fromCurrency.getCode(), toCurrency.getCode());

        // 6. 변환 결과를 detail id 기준으로 맵핑
        Map<Long, PotentialDetailAmounts> convertedById = convertedAmounts.stream()
                .filter(a -> a.getId() != null)
                .collect(Collectors.toMap(PotentialDetailAmounts::getId, a -> a));

        // 7. detail을 potential id 기준으로 그룹핑
        Map<Long, List<MeasurePotentialDetail>> detailsByPotentialId = allDetails.stream()
                .collect(Collectors.groupingBy(MeasurePotentialDetail::getMeasurePotentialId));

        int version = measurePotentialHistoryVersionResolver.nextVersionForMeasure(nodeMeasureId);

        // 8. potential 단위 루프: detail 업데이트 + 이력 저장 + MeasureLog
        for (MeasurePotential potential : potentials) {
            List<MeasurePotentialDetail> details = detailsByPotentialId.getOrDefault(potential.getId(), List.of());
            if (details.isEmpty()) {
                continue;
            }

            // 8-2. potential history 헤더 저장 (changeTypeCode = UPDATE)
            MeasurePotentialHistoryCreateCommand headerCommand = MeasurePotentialHistoryCreateCommand.builder()
                    .measurePotentialId(potential.getId())
                    .nodeMeasureId(nodeMeasureId)
                    .measureAccountCode(potential.getMeasureAccountCode())
                    .measureAccountName(potential.getMeasureAccountName())
                    .currencyCode(toCurrency.getCode())
                    .version(version)
                    .isChanged(false)
                    .isChangedMeasureAccountCode(false)
                    .isChangedMeasureAccountName(false)
                    .regId(regId)
                    .regDtm(now)
                    .build();
            MeasurePotentialHistory historyEntity = measurePotentialHistoryMapper.toHistoryEntity(headerCommand);
            // TODO: remove legacy potential_change_type_code dependent flow completely.
            // historyEntity.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.UPDATE.getCode());
            MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(historyEntity);

            // 8-3. detail 단위 루프: 원본 snapshot → 변환값 적용 → save → detail 이력 저장
            for (MeasurePotentialDetail detail : details) {
                PotentialDetailAmounts converted = convertedById.get(detail.getId());
                if (converted == null) {
                    continue;
                }

                // isChanged* 계산을 위해 수정 전 원본 금액을 별도 객체에 snapshot
                MeasurePotentialDetail snapshot = snapshotAmounts(detail);

                // 변환된 금액을 detail 엔티티에 적용 후 저장
                applyAmounts(detail, converted, regId, now);
                measurePotentialDetailCommandPort.save(detail);

                // snapshot(원본)과 수정된 detail 엔티티로 isChanged* 자동 계산하여 이력 저장
                MeasurePotentialHistoryCreateCommand detailCommand = MeasurePotentialHistoryCreateCommand.of(
                        potential, snapshot, detail, version, regId, now, false, toCurrency.getCode());
                MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = detailCommand.getDetail();
                if (detailCmd != null) {
                    MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                            .toDetailHistoryEntity(savedHistory.getId(), detailCmd, regId, now);
                    measurePotentialDetailHistoryCommandPort.save(detailHistory);
                }
            }

            // 8-4. potential 1건당 MeasureLog 1건 저장 (POTENTIAL / POTENTIAL_UPDATE)
            measureLogCommandPort.save(
                    nodeMeasureId,
                    measure.getMeasureLevelCode(),
                    ComMeasureLogTargetCode.POTENTIAL.getCode(),
                    ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode(),
                    savedHistory.getId(),
                    version);
        }
    }

    /** MeasurePotentialDetail → PotentialDetailAmounts (id 포함, convertList 입력용) */
    private static PotentialDetailAmounts toPotentialDetailAmounts(MeasurePotentialDetail d) {
        return PotentialDetailAmounts.builder()
                .id(d.getId())
                .year(d.getYear())
                .amountJan(d.getAmountJan())
                .amountFeb(d.getAmountFeb())
                .amountMar(d.getAmountMar())
                .amountApr(d.getAmountApr())
                .amountMay(d.getAmountMay())
                .amountJun(d.getAmountJun())
                .amountJul(d.getAmountJul())
                .amountAug(d.getAmountAug())
                .amountSep(d.getAmountSep())
                .amountOct(d.getAmountOct())
                .amountNov(d.getAmountNov())
                .amountDec(d.getAmountDec())
                .totalAmount(d.getTotalAmount())
                .build();
    }

    /** 이력 비교용 원본 금액 snapshot (JPA 엔티티 in-place 수정 전 호출해야 함) */
    private static MeasurePotentialDetail snapshotAmounts(MeasurePotentialDetail d) {
        MeasurePotentialDetail snap = new MeasurePotentialDetail();
        snap.setId(d.getId());
        snap.setYear(d.getYear());
        snap.setAmountJan(d.getAmountJan());
        snap.setAmountFeb(d.getAmountFeb());
        snap.setAmountMar(d.getAmountMar());
        snap.setAmountApr(d.getAmountApr());
        snap.setAmountMay(d.getAmountMay());
        snap.setAmountJun(d.getAmountJun());
        snap.setAmountJul(d.getAmountJul());
        snap.setAmountAug(d.getAmountAug());
        snap.setAmountSep(d.getAmountSep());
        snap.setAmountOct(d.getAmountOct());
        snap.setAmountNov(d.getAmountNov());
        snap.setAmountDec(d.getAmountDec());
        snap.setTotalAmount(d.getTotalAmount());
        return snap;
    }

    /** 변환된 금액을 detail 엔티티에 적용 */
    private static void applyAmounts(MeasurePotentialDetail target, PotentialDetailAmounts amounts, String regId, LocalDateTime now) {
        target.setAmountJan(amounts.getAmountJan());
        target.setAmountFeb(amounts.getAmountFeb());
        target.setAmountMar(amounts.getAmountMar());
        target.setAmountApr(amounts.getAmountApr());
        target.setAmountMay(amounts.getAmountMay());
        target.setAmountJun(amounts.getAmountJun());
        target.setAmountJul(amounts.getAmountJul());
        target.setAmountAug(amounts.getAmountAug());
        target.setAmountSep(amounts.getAmountSep());
        target.setAmountOct(amounts.getAmountOct());
        target.setAmountNov(amounts.getAmountNov());
        target.setAmountDec(amounts.getAmountDec());
        target.setTotalAmount(amounts.getTotalAmount());
        target.setUpdId(regId);
        target.setUpdDtm(now);
    }
}
