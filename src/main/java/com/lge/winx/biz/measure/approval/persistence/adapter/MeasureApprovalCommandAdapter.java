package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureDropApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureOwnerTransferApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalHistoryJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureDropApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureOwnerTransferApprovalJpaRepository;

import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalCommandAdapter implements MeasureApprovalCommandPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final MeasureOwnerTransferApprovalJpaRepository measureOwnerTransferApprovalJpaRepository;
    private final MeasureDropApprovalJpaRepository measureDropApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;
    private final MeasureApprovalHistoryJpaRepository measureApprovalHistoryJpaRepository;

    @Override
    public Long create(MeasureApprovalSaveCommand command) {
        MeasureApproval entity = new MeasureApproval();
        entity.setNodeMeasureId(command.getNodeMeasureId());
        entity.setApprovalTypeCode(command.getApprovalTypeCode());
        entity.setApprovalStatusCode(command.getApprovalStatusCode());
        entity.setMeasureLevelCode(command.getMeasureLevelCode());
        entity.setRequesterId(command.getRequesterId());
        entity.setRequestDate(command.getRequestDate());
        entity.setComment(command.getComment());
        entity.setRequestCount(command.getRequestCount() != null ? command.getRequestCount() : 0);
        entity.setRegId(command.getRegId());
        entity.setRegDtm(AppClock.nowDateTime());

        return measureApprovalJpaRepository.save(entity).getId();
    }

    @Override
    public void createLevelApprovalDetail(Long measureApprovalId, String fromMeasureLevelCode, String toMeasureLevelCode) {
        MeasureLevelApproval detail = new MeasureLevelApproval();
        detail.setMeasureApprovalId(measureApprovalId);
        detail.setFromMeasureLevelCode(fromMeasureLevelCode);
        detail.setToMeasureLevelCode(toMeasureLevelCode);
        detail.setRegId(ContextInfoUtil.getContextUser().id());
        detail.setRegDtm(AppClock.nowDateTime());
        measureLevelApprovalJpaRepository.save(detail);
    }

    @Override
    public void createOwnerTransferDetail(Long measureApprovalId, Long fromOwnerId, Long toOwnerId, String transferReason) {
        MeasureOwnerTransferApproval entity = new MeasureOwnerTransferApproval();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setFromOwnerId(fromOwnerId);
        entity.setToOwnerId(toOwnerId);
        entity.setTransferReason(transferReason);
        entity.setRegId(ContextInfoUtil.getContextUser().id());
        entity.setRegDtm(AppClock.nowDateTime());
        measureOwnerTransferApprovalJpaRepository.save(entity);
    }

    @Override
    public void createDropDetail(Long measureApprovalId, String dropReason) {
        MeasureDropApproval entity = new MeasureDropApproval();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setDropReason(dropReason);
        entity.setRegId(ContextInfoUtil.getContextUser().id());
        entity.setRegDtm(AppClock.nowDateTime());
        measureDropApprovalJpaRepository.save(entity);
    }

    @Override
    public Long saveApproverForRequest(Long measureApprovalId, Long approverId, int approvalOrder) {
        MeasureApprover entity = new MeasureApprover();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setApproverId(approverId);
        entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.REQUEST.getCode());
        entity.setApprovalOrder(approvalOrder);
        entity.setRequestedDate(AppClock.nowDateTime());
        entity.setRegId(ContextInfoUtil.getContextUser().id());
        entity.setRegDtm(AppClock.nowDateTime());
        return measureApproverJpaRepository.save(entity).getId();
    }

    @Override
    public Long saveApprovalHistoryForRequest(Long measureApprovalId, Long measureApproverId, Long nodeMeasureId,
            String measureLevelCode, String approvalTypeCode, String approvalLogTypeCode, String comment) {
        MeasureApprovalHistory entity = new MeasureApprovalHistory();
        entity.setMeasureApprovalId(measureApprovalId);
        entity.setMeasureApproverId(measureApproverId);
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setMeasureLevelCode(measureLevelCode);
        entity.setApprovalTypeCode(approvalTypeCode);
        entity.setApprovalLogTypeCode(approvalLogTypeCode);
        entity.setComment(comment);
        entity.setRegId(ContextInfoUtil.getContextUser().id());
        entity.setRegDtm(AppClock.nowDateTime());
        return measureApprovalHistoryJpaRepository.save(entity).getId();
    }

    @Override
    public void updateApproverAsApproved(Long measureApproverId, Long actualApproverId) {
        MeasureApprover entity = measureApproverJpaRepository.findById(measureApproverId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.APPROVED.getCode());
        entity.setApprovedDate(AppClock.nowDateTime());
        entity.setActualApproverId(actualApproverId);
        entity.setUpdId(actualApproverId.toString());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApproverJpaRepository.save(entity);
    }

    @Override
    public void updateApprovalAsApproved(Long measureApprovalId) {
        MeasureApproval entity = measureApprovalJpaRepository.findById(measureApprovalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalStatusCode(ComApprovalStatusCode.APPROVED.getCode());
        entity.setApprovedDate(AppClock.nowDateTime());
        entity.setUpdId(ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApprovalJpaRepository.save(entity);
    }

    @Override
    public void updateApproverAsRejected(Long measureApproverId, Long actualApproverId) {
        MeasureApprover entity = measureApproverJpaRepository.findById(measureApproverId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.RE_REVIEW.getCode());
        entity.setRejectedDate(AppClock.nowDateTime());
        entity.setActualApproverId(actualApproverId);
        entity.setUpdId(actualApproverId != null ? actualApproverId.toString() : ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApproverJpaRepository.save(entity);
    }

    @Override
    public void updateApprovalAsRejected(Long measureApprovalId) {
        MeasureApproval entity = measureApprovalJpaRepository.findById(measureApprovalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalStatusCode(ComApprovalStatusCode.RE_REVIEW.getCode());
        entity.setRejectedDate(AppClock.nowDateTime());
        entity.setUpdId(ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApprovalJpaRepository.save(entity);
    }

    @Override
    public void updateApprovalAsApprovalCancelled(Long measureApprovalId) {
        MeasureApproval entity = measureApprovalJpaRepository.findById(measureApprovalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalStatusCode(ComApprovalStatusCode.APPROVAL_CANCELLED.getCode());
        entity.setApprovalCancelledDate(AppClock.nowDateTime());
        entity.setUpdId(ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApprovalJpaRepository.save(entity);
    }

    @Override
    public void updateApproverAsCancelled(Long measureApproverId) {
        MeasureApprover entity = measureApproverJpaRepository.findById(measureApproverId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.APPROVAL_CANCELLED.getCode());
        entity.setApprovalCancelledDate(AppClock.nowDateTime());
        entity.setUpdId(ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApproverJpaRepository.save(entity);
    }



    @Override
    public void updateApproversToSkippedByApprovalCancel(List<Long> measureApproverIds) {
        if (measureApproverIds == null || measureApproverIds.isEmpty()) {
            return;
        }
        List<MeasureApprover> entities = measureApproverJpaRepository.findAllById(measureApproverIds);
        String updId = ContextInfoUtil.getContextUser().id();
        for (MeasureApprover entity : entities) {
            entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.SKIPPED_BY_APPROVAL_CANCEL.getCode());
            entity.setApprovalCancelledDate(AppClock.nowDateTime());
            entity.setUpdId(updId);
            entity.setUpdDtm(AppClock.nowDateTime());
        }
        measureApproverJpaRepository.saveAll(entities);
    }

    @Override
    public void updateApprovalAsRequestCancelled(Long measureApprovalId) {
        MeasureApproval entity = measureApprovalJpaRepository.findById(measureApprovalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        entity.setApprovalStatusCode(ComApprovalStatusCode.CANCELLED.getCode());
        entity.setRequestCancelledDate(AppClock.nowDateTime());
        entity.setUpdId(ContextInfoUtil.getContextUser().id());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureApprovalJpaRepository.save(entity);
    }

    @Override
    public void updateApproversAsRequestCancelled(Long measureApprovalId) {
        List<MeasureApprover> approvers = measureApproverJpaRepository
                .findByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
                        measureApprovalId, ComApprovalApproverStatusCode.REQUEST.getCode());
        String updId = ContextInfoUtil.getContextUser().id();
        for (MeasureApprover entity : approvers) {
            entity.setApprovalApproverStatusCode(ComApprovalApproverStatusCode.REQUEST_CANCELLED.getCode());
            entity.setApprovalCancelledDate(AppClock.nowDateTime());
            entity.setUpdId(updId);
            entity.setUpdDtm(AppClock.nowDateTime());
        }
        measureApproverJpaRepository.saveAll(approvers);
    }
}
