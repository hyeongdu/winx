package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.PendingApprovalItem;
import java.util.List;

/**
 * 승인 일배치(메일/알림)용 승인 요청 조회 Port.
 */
public interface MeasureApprovalDailyQueryPort {

    /**
     * 요청(REQUEST) 상태인 승인 건 중, 현재 승인자에게 메일/알림을 발송할 대상 전체 조회.
     */
    List<PendingApprovalItem> findAllPendingApprovalsForDailyJob();
}

