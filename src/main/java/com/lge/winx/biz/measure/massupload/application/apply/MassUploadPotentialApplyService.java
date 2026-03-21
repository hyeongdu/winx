package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mass Upload — Potential 시트 적용. IL1은 Plan 컬럼만 합산.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadPotentialApplyService {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final PotentialExecutionSaveUseCase potentialExecutionSaveUseCase;

    public void applyPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                   Map<String, MeasureAccount> accountByNameEn) {
        if (dto.getPotentialRows() == null || dto.getPotentialRows().isEmpty()) {
            return;
        }
        Long nodeMeasureId = measure.getId();
        Integer startYear = measure.getStartYear();
        Integer endYear = measure.getEndYear();
        if (startYear == null || endYear == null) {
            return;
        }
        boolean il1OnlyPlan = MeasureLevelCode.IL1.getCode().equals(measure.getMeasureLevelCode());

        List<MeasurePotential> existingPotentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            String account2 = MassUploadApplyCellSupport.cellPotential(row, MassUploadHeader.ACCOUNT2);
            MeasureAccount account = account2 != null && !account2.isBlank()
                    ? accountByNameEn.get(account2.trim().toLowerCase())
                    : null;
            final String accountCode;
            final String accountName;
            if (account != null && account.getCode() != null && !account.getCode().isBlank()) {
                String code = account.getCode().trim();
                if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code)
                        || MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(code)) {
                    accountCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
                    accountName = account2 != null && !account2.isBlank() ? account2.trim() : null;
                } else {
                    accountCode = code;
                    accountName = account.getName();
                }
            } else {
                accountCode = null;
                accountName = null;
            }
            if (accountCode == null) {
                continue;
            }

            Optional<MeasurePotential> potentialOpt = existingPotentials.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst();
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            BigDecimal amountMultiplier = MassUploadCurrencyResolver.getPotentialAmountMultiplier(
                    measure.getCurrencyCode() != null ? measure.getCurrencyCode() : "KRW");

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                BigDecimal totalAmount = row.getCells() != null
                        ? MassUploadApplyCellSupport.sumYearAmountFromCells(row.getCells(), year, il1OnlyPlan)
                        : BigDecimal.ZERO;
                if (totalAmount == null) {
                    totalAmount = BigDecimal.ZERO;
                }
                totalAmount = totalAmount.multiply(amountMultiplier);
                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                if (potentialOpt.isPresent()) {
                    item.setId(potentialOpt.get().getId());
                    existingDetails.stream()
                            .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                            .findFirst()
                            .ifPresent(d -> item.setDetailId(d.getId()));
                } else {
                    item.setId(null);
                }
                item.setAmountJan(null);
                item.setAmountFeb(null);
                item.setAmountMar(null);
                item.setAmountApr(null);
                item.setAmountMay(null);
                item.setAmountJun(null);
                item.setAmountJul(null);
                item.setAmountAug(null);
                item.setAmountSep(null);
                item.setAmountOct(null);
                item.setAmountNov(null);
                item.setAmountDec(null);

                SavePotentialExecutionRequest req = new SavePotentialExecutionRequest();
                req.setNodeMeasureId(nodeMeasureId);
                req.setPotentials(List.of(item));
                log.debug("[MassUpload] saving potential | trackingId={} nodeMeasureId={} accountCode={} year={}",
                        trackingId, nodeMeasureId, accountCode, yearVal);
                potentialExecutionSaveUseCase.savePotentials(req);
                if (potentialOpt.isEmpty()) {
                    Optional<MeasurePotential> created = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                            .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                                    && ((accountName == null && p.getMeasureAccountName() == null)
                                    || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                            .filter(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()).stream()
                                    .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                            .findFirst();
                    if (created.isPresent()) {
                        potentialOpt = created;
                        existingPotentials.add(created.get());
                        existingDetails = measurePotentialDetailQueryPort.findByMeasurePotentialId(created.get().getId());
                    }
                }
            }
        }
        log.debug("[MassUpload] potentials saved trackingId={} rows={}", trackingId, dto.getPotentialRows().size());
    }
}
