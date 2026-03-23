package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measureLog.application.component.PotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialPlanUpdateUseCase;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialPlanUpdateService implements PotentialPlanUpdateUseCase {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialCommandPort measurePotentialCommandPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;
    private final PotentialDataConvertWithFx potentialDataConvertWithFx;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final PotentialHistoryRecorder potentialHistoryRecorder;

    @Override
    public void updatePotentialPlan(PotentialPlanUpdateCommand command) {
        if (command == null || command.getMeasureId() == null) {
            return;
        }

        //TODO: Measure를 받을 수 있는지 문의 필요

        String regId = ContextInfoUtil.getContextMemberNoToString();
        Long measureId = command.getMeasureId();
        String fromCurrencyCode = command.getFromCurrencyCode();
        String toCurrencyCode = command.getToCurrencyCode();
        Map<Long, PotentialPlanChangeDto> changes = command.getChanges();

        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                        "id: " + measureId));
        int historyVersion = potentialHistoryRecorder.openVersion(measureId);

        // 1. 통화 변경: from != to 이면 기존 DB의 MeasurePotentialDetail 환율 적용
        if (fromCurrencyCode != null && toCurrencyCode != null
                && !fromCurrencyCode.equals(toCurrencyCode)) {
            applyCurrencyChange(measureId, measure, fromCurrencyCode, toCurrencyCode, regId, historyVersion);
        }

        // 2 & 3. changes 처리 (신규 추가 / accountCode 변경)
        if (changes != null && !changes.isEmpty()) {
            processChanges(measureId, measure, changes, regId, historyVersion);
        }
    }

    /**
     * 통화 변경 시 기존 DB의 MeasurePotentialDetail 전건에 환율 적용 후 저장.
     * {@link com.lge.winx.biz.measure.potential.application.PotentialPlanCurrencyChangeService#applyPlanCurrencyChange} 참고.
     */
    private void applyCurrencyChange(Long measureId, NodeMeasure measure,
            String fromCurrencyCode, String toCurrencyCode, String regId, int historyVersion) {

        List<MeasurePotentialDetail> details = getPotentialDetails(
                measureId, fromCurrencyCode, toCurrencyCode, regId);
        if (details == null) return;

        List<PotentialDetailAmounts> inputAmounts = details.stream()
                .map(PotentialPlanUpdateService::fromDetail)
                .toList();

        List<PotentialDetailAmounts> convertedList = potentialDataConvertWithFx.convertList(
                inputAmounts, measure.getNodeBusinessId(), fromCurrencyCode, toCurrencyCode);

        // id → detail 매핑 (루프 내 stream 탐색 제거)
        Map<Long, MeasurePotentialDetail> detailById = details.stream()
                .collect(java.util.stream.Collectors.toMap(MeasurePotentialDetail::getId, d -> d));

        // potentialId → potential 매핑 (history용)
        Map<Long, MeasurePotential> potentialById = measurePotentialQueryPort
                .findActiveByNodeMeasureId(measureId).stream()
                .collect(java.util.stream.Collectors.toMap(MeasurePotential::getId, p -> p));

        LocalDateTime now = AppClock.nowDateTime();
        for (PotentialDetailAmounts a : convertedList) {
            if (a.getId() == null) {
                log.warn("CHECK!! 통화 변경 대상 MeasurePotentialDetail 없음. regId:{}, measureId: {}, fromCurrencyCode: {}, toCurrencyCode: {}",
                         regId, measureId, fromCurrencyCode, toCurrencyCode);
                continue;
            }
            MeasurePotentialDetail detail = detailById.get(a.getId());
            if (detail == null) {
                continue;
            }

            // history: 변환 전 원본으로 스냅샷 생성
            MeasurePotentialDetail newDetailSnapshot = toNewDetailSnapshot(detail, a);

            MeasurePotential parentPotential = potentialById.get(detail.getMeasurePotentialId());
            if (parentPotential != null) {
                potentialHistoryRecorder.recordFromDetail(
                        historyVersion, parentPotential, detail, newDetailSnapshot, measure, regId, now, false);
            }

            applyAmounts(detail, a);
            detail.setUpdId(regId);
            detail.setUpdDtm(now);
        }
        // 일괄 저장
        measurePotentialDetailRepository.saveAll(details);
    }

    private List<MeasurePotentialDetail> getPotentialDetails(Long measureId, String fromCurrencyCode,
                                                                    String toCurrencyCode, String regId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);
        if (potentials.isEmpty()) {
            log.warn("CHECK!! 통화 변경 대상 MeasurePotential 없음. regId:{}, measureId: {}, fromCurrencyCode: {}, toCurrencyCode: {}",
                     regId, measureId, fromCurrencyCode, toCurrencyCode);
            return null;
        }

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> details =
                measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(potentialIds);
        if (details.isEmpty()) {
            log.warn("CHECK!! 통화 변경 대상 MeasurePotentialDetail 없음. regId:{}, measureId: {}, fromCurrencyCode: {}, toCurrencyCode: {}",
                     regId, measureId, fromCurrencyCode, toCurrencyCode);
            return null;
        }
        return details;
    }

    /** changes Map 순회: prev=null → 신규 추가, prev!=null → accountCode 변경 */
    private void processChanges(Long measureId, NodeMeasure measure,
            Map<Long, PotentialPlanChangeDto> changes, String regId, int historyVersion) {
        for (Map.Entry<Long, PotentialPlanChangeDto> entry : changes.entrySet()) {
            PotentialPlanChangeDto change = entry.getValue();
            PotentialPlanChangeSnapshot prev = change.getPrev();
            PotentialPlanChangeSnapshot current = change.getCurrent();

            if (prev == null && current != null) {
                insertNewPotential(measureId, measure, current, regId, historyVersion);
            } else if (prev != null && current != null) {
                updateAccountCode(prev, current, regId, measure, historyVersion);
            }
        }
    }

    /** 신규 추가: current의 accountCode/accountName/detailList로 MeasurePotential + MeasurePotentialDetail insert */
    private void insertNewPotential(Long measureId, NodeMeasure measure,
            PotentialPlanChangeSnapshot current, String regId, int historyVersion) {
        // 이미 동일 accountCode가 존재하면 중복 추가하지 않음
        List<MeasurePotential> existing = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);
        boolean alreadyExists = existing.stream()
                .anyMatch(p -> Objects.equals(p.getMeasureAccountCode(), current.getAccountCode()));
        if (alreadyExists) {
            log.warn("CHECK!! 신규 추가 대상 accountCode 이미 존재. regId:{}, measureId: {}, accountCode: {}",
                     regId, measureId, current.getAccountCode());
            return;
        }

        LocalDateTime now = AppClock.nowDateTime();

        MeasurePotential potential = new MeasurePotential();
        potential.setNodeMeasureId(measureId);
        potential.setMeasureAccountCode(current.getAccountCode());
        potential.setMeasureAccountName(current.getAccountName());
        potential.setIsActive(true);
        potential.setRegId(regId);
        potential.setRegDtm(now);
        MeasurePotential saved = measurePotentialCommandPort.save(potential);

        if (current.getDetailList() != null) {
            List<MeasurePotentialDetail> newDetails = current.getDetailList().stream()
                    .map(item -> {
                        MeasurePotentialDetail detail = new MeasurePotentialDetail();
                        detail.setMeasurePotentialId(saved.getId());
                        detail.setYear(item.getYear());
                        detail.setAmountJan(item.getAmountJan());
                        detail.setAmountFeb(item.getAmountFeb());
                        detail.setAmountMar(item.getAmountMar());
                        detail.setAmountApr(item.getAmountApr());
                        detail.setAmountMay(item.getAmountMay());
                        detail.setAmountJun(item.getAmountJun());
                        detail.setAmountJul(item.getAmountJul());
                        detail.setAmountAug(item.getAmountAug());
                        detail.setAmountSep(item.getAmountSep());
                        detail.setAmountOct(item.getAmountOct());
                        detail.setAmountNov(item.getAmountNov());
                        detail.setAmountDec(item.getAmountDec());
                        detail.setTotalAmount(item.getTotalAmount());
                        detail.setRegId(regId);
                        detail.setRegDtm(now);
                        return detail;
                    })
                    .toList();
            List<MeasurePotentialDetail> savedDetails = measurePotentialDetailRepository.saveAll(newDetails);

            // history: 신규 추가 건별 이력 저장
            for (MeasurePotentialDetail savedDetail : savedDetails) {
                potentialHistoryRecorder.recordFromDetail(
                        historyVersion, saved, null, savedDetail, measure, regId, now, true);
            }
        }
    }

    /** accountCode 변경: prev의 accountCode로 기존 MeasurePotential 조회 → current의 accountCode/accountName으로 변경 */
    private void updateAccountCode(PotentialPlanChangeSnapshot prev,
            PotentialPlanChangeSnapshot current, String regId, NodeMeasure measure, int historyVersion) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measure.getId());

        LocalDateTime now = AppClock.nowDateTime();

        potentials.stream()
                .filter(p -> Objects.equals(p.getMeasureAccountCode(), prev.getAccountCode()))
                .findFirst()
                .ifPresent(potential -> {
                    // history: accountCode 변경 전 스냅샷 저장, detail은 금액 변경 없음(isChanged 모두 false)
                    List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                            .findByMeasurePotentialIdIn(List.of(potential.getId()));
                    for (MeasurePotentialDetail detail : details) {
                        potentialHistoryRecorder.recordFromDetail(
                                historyVersion, potential, detail, detail, measure, regId, now, false);
                    }

                    potential.setMeasureAccountCode(current.getAccountCode());
                    potential.setMeasureAccountName(current.getAccountName());
                    potential.setUpdId(regId);
                    potential.setUpdDtm(now);
                    measurePotentialCommandPort.save(potential);
                });
    }

    /** 환율 적용된 금액을 detail 엔티티에 반영 */
    private static void applyAmounts(MeasurePotentialDetail detail, PotentialDetailAmounts a) {
        detail.setAmountJan(a.getAmountJan());
        detail.setAmountFeb(a.getAmountFeb());
        detail.setAmountMar(a.getAmountMar());
        detail.setAmountApr(a.getAmountApr());
        detail.setAmountMay(a.getAmountMay());
        detail.setAmountJun(a.getAmountJun());
        detail.setAmountJul(a.getAmountJul());
        detail.setAmountAug(a.getAmountAug());
        detail.setAmountSep(a.getAmountSep());
        detail.setAmountOct(a.getAmountOct());
        detail.setAmountNov(a.getAmountNov());
        detail.setAmountDec(a.getAmountDec());
        detail.setTotalAmount(a.getTotalAmount());
    }

    /** MeasurePotentialDetail → PotentialDetailAmounts (convertList 입력용) */
    private static PotentialDetailAmounts fromDetail(MeasurePotentialDetail d) {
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

    /** 환율 변환된 금액으로 history용 스냅샷 생성 (원본 detail의 id/year + 변환된 금액) */
    private static MeasurePotentialDetail toNewDetailSnapshot(
            MeasurePotentialDetail original, PotentialDetailAmounts converted) {
        MeasurePotentialDetail snapshot = new MeasurePotentialDetail();
        snapshot.setId(original.getId());
        snapshot.setMeasurePotentialId(original.getMeasurePotentialId());
        snapshot.setYear(original.getYear());
        snapshot.setAmountJan(converted.getAmountJan());
        snapshot.setAmountFeb(converted.getAmountFeb());
        snapshot.setAmountMar(converted.getAmountMar());
        snapshot.setAmountApr(converted.getAmountApr());
        snapshot.setAmountMay(converted.getAmountMay());
        snapshot.setAmountJun(converted.getAmountJun());
        snapshot.setAmountJul(converted.getAmountJul());
        snapshot.setAmountAug(converted.getAmountAug());
        snapshot.setAmountSep(converted.getAmountSep());
        snapshot.setAmountOct(converted.getAmountOct());
        snapshot.setAmountNov(converted.getAmountNov());
        snapshot.setAmountDec(converted.getAmountDec());
        snapshot.setTotalAmount(converted.getTotalAmount());
        return snapshot;
    }
}
