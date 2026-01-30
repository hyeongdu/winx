package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalHistoryJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLogJpaRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalCommandAdapter implements MeasureApprovalCommandPort {

    private static final String REG_ID_SYSTEM = "SYSTEM";

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;
    private final MeasureApprovalHistoryJpaRepository measureApprovalHistoryJpaRepository;
    private final MeasureLogJpaRepository measureLogJpaRepository;

    @Override
    public Long save(MeasureApprovalSaveCommand command) {
        boolean isCreate = command.getId() == null;
        MeasureApproval entity = isCreate
                ? new MeasureApproval()
                : measureApprovalJpaRepository.findById(command.getId()).orElseGet(MeasureApproval::new);

        if (!isCreate) {
            entity.setId(command.getId());
        }
        entity.setNodeMeasureId(command.getNodeMeasureId());
        entity.setApprovalTypeCode(command.getApprovalTypeCode());
        entity.setApprovalStatusCode(command.getApprovalStatusCode());
        entity.setRequesterId(command.getRequesterId());
        entity.setRequestDate(command.getRequestDate());
        entity.setComment(command.getComment());

        LocalDateTime now = LocalDateTime.now();
        if (isCreate) {
            if (command.getRegId() != null) {
                entity.setRegId(command.getRegId());
            }
            if (entity.getRegDtm() == null) {
                entity.setRegDtm(now);
            }
        } else {
            if (command.getUpdId() != null) {
                entity.setUpdId(command.getUpdId());
            }
            entity.setUpdDtm(command.getUpdDtm() != null ? command.getUpdDtm() : now);
        }

        Long approvalId = measureApprovalJpaRepository.save(entity).getId();
        return approvalId ;
    }

    @Override
    public void saveLevelApprovalDetail(Long measureApprovalId, String fromMeasureLevelCode, String toMeasureLevelCode) {
        LocalDateTime now = LocalDateTime.now();
        MeasureLevelApproval detail = new MeasureLevelApproval();
        detail.setMeasureApprovalId(measureApprovalId);
        detail.setFromMeasureLevelCode(fromMeasureLevelCode);
        detail.setToMeasureLevelCode(toMeasureLevelCode);
        detail.setRegId("SYSTEM");
        detail.setRegDtm(now);
        measureLevelApprovalJpaRepository.save(detail);
    }

    @Override
    public Long saveApproverForRequest(Long measureApprovalId, Long approverId, int approvalOrder,
            LocalDateTime requestedDate) {
        LocalDateTime now = LocalDateTime.now();
        MeasureApprover entity = new MeasureApprover();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setApproverId(approverId);
        entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.REQUEST.getCode());
        entity.setApprovalOrder(approvalOrder);
        entity.setRequestedDate(requestedDate != null ? requestedDate : now);
        entity.setRegId(REG_ID_SYSTEM);
        entity.setRegDtm(now);
        return measureApproverJpaRepository.save(entity).getId();
    }

    @Override
    public Long saveApprovalHistoryForRequest(Long measureApprovalId, Long measureApproverId, Long nodeMeasureId,
            String approvalTypeCode, String approvalLogTypeCode) {
        LocalDateTime now = LocalDateTime.now();
        MeasureApprovalHistory entity = new MeasureApprovalHistory();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setMeasureApproverId(measureApproverId);
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setApprovalTypeCode(approvalTypeCode);
        entity.setApprovalLogTypeCode(approvalLogTypeCode);
        entity.setRegId(REG_ID_SYSTEM);
        entity.setRegDtm(now);
        return measureApprovalHistoryJpaRepository.save(entity).getId();
    }

    @Override
    public void saveMeasureLogForApprovalRequest(Long nodeMeasureId, String measureLevelCode,
            String measureLogTargetCode, String measureLogTypeCode, Long refHistoryId) {
        LocalDateTime now = LocalDateTime.now();
        MeasureLog entity = new MeasureLog();
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setMeasureLevelCode(measureLevelCode);
        entity.setMeasureLogTargetCode(measureLogTargetCode);
        entity.setMeasureLogTypeCode(measureLogTypeCode);
        entity.setRefHistoryId(refHistoryId);
        entity.setRegId(REG_ID_SYSTEM);
        entity.setRegDtm(now);
        measureLogJpaRepository.save(entity);
    }
}
