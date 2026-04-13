package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.component.ApprovalListItemEnricher;
import com.lge.winx.biz.measure.approval.application.component.ApprovalListQueryFilterResolver;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalListQueryPort;
import com.lge.winx.shared.paging.PageSortUtil;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 전체 승인 요청 조회 Service (Approval Query).
 * <ul>
 *   <li>요청취소(02) 건은 제외. 승인취소(04)는 본인이 승인취소한 건만 조회에 포함되며, 그 외 04는 제외.</li>
 *   <li>1) 사업 소속 검증: 요청의 businessId에 대해 context 사용자가 해당 사업에 속해 있는지 확인. 미소속이면 접근 거부.</li>
 *   <li>2) 권한 분기: 해당 사업에서 PMO 또는 Admin 역할이 하나라도 있으면 해당 사업 전체 승인 건 조회(restrictToMyMeasures=false).
 *       그 외(일반 사용자)는 본인이 measure_owner / module_leader / module_controller / board_coach 중 하나인 Measure에 대한 승인 건만 조회(restrictToMyMeasures=true).</li>
 *   <li>3) Measure 필터: 비활성(is_active=false) 또는 Dropped 상태 Measure의 승인 건은 목록에서 제외.</li>
 *   <li>4) 정렬: requestDate/measureId(measureTrackingId)/measureTrackingId/measureName/department/approvalTypeCode/measureLevelCode 허용, 기본은 requestDate 내림차순.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureApprovalApprovalQueryService implements MeasureApprovalApprovalQueryUseCase {

    private final MeasureApprovalListQueryPort measureApprovalListQueryPort;
    private final ApprovalListQueryFilterResolver approvalListQueryFilterResolver;
    private final ApprovalListItemEnricher approvalListItemEnricher;

    /** 정렬 허용 필드. 이 목록에 없는 property로 정렬 요청 시 검증 단계에서 예외 발생 */
    private static final List<String> ALLOWED_SORT_FIELDS = List.of(
            "requestDate",
            "measureId",
            "measureTrackingId",
            "measureName",
            "department",
            "approvalTypeCode",
            "measureLevelCode"
    );

    @Override
    public Page<ApprovalListItemDto> getAllApprovals(ApprovalListRequest request, Pageable pageable) {
        PageSortUtil.validateSort(pageable, ALLOWED_SORT_FIELDS);
        ApprovalListQueryFilter filter = approvalListQueryFilterResolver.resolve(request);
        Page<ApprovalListRawItem> rawPage = measureApprovalListQueryPort.findAll(pageable, filter);
        List<ApprovalListRawItem> rawContent = rawPage.getContent();
        if (rawContent.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0L);
        }
        List<ApprovalListItemDto> content = approvalListItemEnricher.enrich(rawContent, request.getLang());
        return new PageImpl<>(content, pageable, rawPage.getTotalElements());
    }
}
