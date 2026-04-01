package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 승인 목록 조회용 필터 해석·검증.
 * <p>
 * businessId 필수, 사업 소속·권한 검증 후 ApprovalListQueryFilter 반환.
 * Query 서비스와 Export 서비스에서 동일하게 주입해 사용.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class ApprovalListQueryFilterResolver {

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final UserQueryPort userQueryPort;

    /**
     * 요청 DTO를 검증하고 조회용 필터로 변환.
     *
     * @param request API 요청 (businessId 필수)
     * @return 조회 필터 (restrictToMyMeasures, viewerIsPmoOrAdmin 등 설정됨)
     * @throws CustomApiException businessId 미전달 또는 해당 사업 미소속 시
     */
    public ApprovalListQueryFilter resolve(ApprovalListRequest request) {
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        Long businessId = request.getBusinessId();
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Optional<String> roleCodeOpt = userBusinessRoleResolver.findRoleCode(contextUserId, businessId);
        if (roleCodeOpt.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED);
        }
        boolean isPmoOrAdmin = roleCodeOpt
                .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                .isPresent();
        String keyword = request.getKeyword() != null ? request.getKeyword().trim() : null;
        if (keyword != null && keyword.isEmpty()) {
            keyword = null;
        }
        List<Long> keywordOwnerIds = keyword != null ? userQueryPort.findIdsByNameContaining(keyword) : List.of();
        return ApprovalListQueryFilter.builder()
                .businessId(businessId)
                .contextUserId(contextUserId)
                .restrictToMyMeasures(!isPmoOrAdmin)
                .viewerIsPmoOrAdmin(isPmoOrAdmin)
                .measureIds(request.getMeasureIds())
                .measureOwnerIds(request.getMeasureOwnerIds())
                .approverIds(request.getApproverIds())
                .approvalTypeCodes(request.getApprovalTypeCodes())
                .approvalStatusCodes(request.getApprovalStatusCodes())
                .measureLevelCodes(request.getMeasureLevelCodes())
                .year(request.getYear())
                .keyword(keyword)
                .keywordOwnerIds(keywordOwnerIds)
                .build();
    }
}
