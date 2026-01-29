package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalCommandUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 전체 승인 요청 조회 Service (ApprovalCommand - 조회)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureApprovalApprovalCommandService implements MeasureApprovalApprovalCommandUseCase {

    @Override
    public List<Object> getAllApprovals(int page, int size) {
        // TODO: 전체 승인 요청 목록 조회 로직 구현
        return List.of();
    }
}
