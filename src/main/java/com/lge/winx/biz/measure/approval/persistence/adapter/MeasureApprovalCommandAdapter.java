package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.biz.measure.approval.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.approval.persistence.entity.MeasureLevelApproval;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalCommandAdapter implements MeasureApprovalCommandPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;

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

        return measureApprovalJpaRepository.save(entity).getId();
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
}
