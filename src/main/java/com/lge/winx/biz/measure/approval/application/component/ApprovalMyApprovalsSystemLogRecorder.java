package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.MyApprovalsApprovalCancelSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.MyApprovalsApproveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.MyApprovalsExcelDownloadSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.MyApprovalsRecheckSystemLogUseCase;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * My Approvals(05) 메뉴용 system_log 저장. 파라미터 조합은 이 컴포넌트에만 모은다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovalMyApprovalsSystemLogRecorder {

    private final MyApprovalsApproveSystemLogUseCase approveSystemLogUseCase;
    private final MyApprovalsRecheckSystemLogUseCase recheckSystemLogUseCase;
    private final MyApprovalsApprovalCancelSystemLogUseCase approvalCancelSystemLogUseCase;
    private final MyApprovalsExcelDownloadSystemLogUseCase excelDownloadSystemLogUseCase;

    public void recordApproveLevelUp(NodeMeasure measure, MeasureLevelApproval levelApproval) {
        if (levelApproval == null) {
            return;
        }
        MeasureLevelCode targetLevel = toLevelOrNull(levelApproval.getToMeasureLevelCode());
        if (targetLevel == null) {
            return;
        }
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        approveSystemLogUseCase.save(targetLevel, ComApprovalTypeCode.LEVEL_UP,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordApproveDrop(NodeMeasure measure, String measureLevelCodeOnApproval) {
        MeasureLevelCode level = toLevelOrNull(measureLevelCodeOnApproval);
        if (level == null) {
            return;
        }
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        approveSystemLogUseCase.save(level, ComApprovalTypeCode.DROP,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordApproveAuthorityTransfer(NodeMeasure measure) {
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        approveSystemLogUseCase.save(null, ComApprovalTypeCode.AUTHORITY_TRANSFER,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordRecheckLevelUp(NodeMeasure measure, String toMeasureLevelCode) {
        MeasureLevelCode targetLevel = toLevelOrNull(toMeasureLevelCode);
        if (targetLevel == null) {
            return;
        }
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        recheckSystemLogUseCase.save(targetLevel, ComApprovalTypeCode.LEVEL_UP,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordRecheckDrop(NodeMeasure measure, String measureLevelCodeOnApproval) {
        MeasureLevelCode level = toLevelOrNull(measureLevelCodeOnApproval);
        if (level == null) {
            return;
        }
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        recheckSystemLogUseCase.save(level, ComApprovalTypeCode.DROP,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordRecheckAuthorityTransfer(NodeMeasure measure) {
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        recheckSystemLogUseCase.save(null, ComApprovalTypeCode.AUTHORITY_TRANSFER,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordLevelUpApprovalCancel(NodeMeasure measure, MeasureLevelApproval levelApproval) {
        if (levelApproval == null) {
            return;
        }
        MeasureLevelCode targetLevel = toLevelOrNull(levelApproval.getToMeasureLevelCode());
        if (targetLevel == null) {
            return;
        }
        if (!hasBusinessAndMeasure(measure)) {
            return;
        }
        approvalCancelSystemLogUseCase.save(targetLevel, ApprovalRequestTypeCode.LEVEL_UP,
                measure.getNodeBusinessId(), measure.getId());
    }

    public void recordExcelDownload(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            log.warn("My Approvals system_log(엑셀) 생략: nodeBusinessId 없음");
            return;
        }
        excelDownloadSystemLogUseCase.save(nodeBusinessId);
    }

    private static boolean hasBusinessAndMeasure(NodeMeasure measure) {
        if (measure == null || measure.getId() == null || measure.getNodeBusinessId() == null) {
            return false;
        }
        return true;
    }

    private static MeasureLevelCode toLevelOrNull(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return MeasureLevelCode.fromCode(code);
        } catch (IllegalArgumentException e) {
            log.warn("My Approvals system_log 생략: 알 수 없는 measure_level_code={}", code);
            return null;
        }
    }
}
