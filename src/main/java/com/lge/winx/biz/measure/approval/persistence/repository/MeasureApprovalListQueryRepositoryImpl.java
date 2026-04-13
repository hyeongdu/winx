package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * 승인 목록 동적 조회 구현.
 * JPQL로 MeasureApproval + NodeMeasure + MeasureLevelApproval(레벨상향 시) 조인 후,
 * 필터 조건에 따라 페이징 조회. NodeMeasure는 is_active=true 이고 measure_status가 Dropped가 아닌 건만 포함.
 * <p>
 * restrictToMyMeasures 시 역할별 단계 가시성: Controller/Leader는
 * {@code measure_approver}에 요청(00) 상태 행이 있을 때만 해당 {@code approval_order} 구간으로 노출한다.
 * 대기 행이 없을 때(승인 완료 등) {@code ap.id is null}로 통과시키면 동일 measure의 모든 이력이 뜨므로 사용하지 않는다.
 * 헤더 승인취소(04)이고 본인이 취소 처리한 approver 행(03)이 있는 경우는 예외로 포함한다.
 * </p>
 * <p>
 * {@code approvalStatusCodes}가 있으면 필터는 DB 헤더({@code a.approvalStatusCode})가 아니라
 * {@link com.lge.winx.biz.measure.approval.persistence.adapter.MeasureApprovalListQueryAdapter}에서
 * 목록 응답에 쓰는 표시용 상태( effectiveStatus + Controller/Leader 순차 승인 시 본인 단계 승인 표시 )와 동일한 기준으로 적용한다.
 * </p>
 * <p>
 * {@code approverIds}가 있으면, 동일 Adapter에서 한 행에 대해 고르는 표시 승인자({@code displayApprover})의
 * 사용자 ID({@code coalesce(actualApproverId, approverId)})만 필터에 일치시킨다.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalListQueryRepositoryImpl implements MeasureApprovalListQueryRepository {

    private final EntityManager entityManager;

    /**
     * PMO/Admin 여부에 따라 measure_approver 단계를 반영한 "표시용 기준 상태" (Adapter의 effectiveStatus 와 동일).
     */
    private static final String EFFECTIVE_STATUS_FOR_DISPLAY_JPQL =
            "CASE "
                    + "WHEN :viewerIsPmoOrAdmin = false THEN a.approvalStatusCode "
                    + "WHEN NOT EXISTS (SELECT 1 FROM MeasureApprover maE0 WHERE maE0.measureApprovalId = a.id) THEN a.approvalStatusCode "
                    + "WHEN EXISTS (SELECT 1 FROM MeasureApprover maE1 WHERE maE1.measureApprovalId = a.id AND maE1.approvalApproverStatusCode = '00') THEN '00' "
                    + "WHEN NOT EXISTS (SELECT 1 FROM MeasureApprover maE2 WHERE maE2.measureApprovalId = a.id AND maE2.approvalApproverStatusCode <> '01') "
                    + "AND EXISTS (SELECT 1 FROM MeasureApprover maE3 WHERE maE3.measureApprovalId = a.id) THEN '01' "
                    + "ELSE a.approvalStatusCode "
                    + "END";

    /**
     * Adapter {@code toRawItem}: showingViewerApprovedRow 이면 '01', 아니면 effectiveStatus.
     */
    private static String displayApprovalStatusForListJpql() {
        return "CASE WHEN ("
                + ":viewerIsPmoOrAdmin = false AND :contextUserId IS NOT NULL AND ("
                + EFFECTIVE_STATUS_FOR_DISPLAY_JPQL
                + ") <> '01' AND EXISTS (SELECT 1 FROM MeasureApprover apv WHERE apv.measureApprovalId = a.id AND apv.approvalApproverStatusCode = '01' AND apv.actualApproverId = :contextUserId) AND "
                + "(m.moduleControllerId = :contextUserId OR m.moduleLeaderId = :contextUserId)"
                + ") THEN '01' ELSE ("
                + EFFECTIVE_STATUS_FOR_DISPLAY_JPQL
                + ") END";
    }

    /**
     * Adapter {@code MeasureApprovalListQueryAdapter#toRawItemList} 의 displayApprover 선택과 동치인 행만
     * {@code approverIds}에 매칭시키는 조건 (페이징 전에 적용).
     */
    private static String displayApproverMatchesApproverIdsConditionJpql() {
        String effFullApproved =
                "("
                        + "(:viewerIsPmoOrAdmin = false AND a.approvalStatusCode = '01') "
                        + "OR (:viewerIsPmoOrAdmin = true AND NOT EXISTS (SELECT 1 FROM MeasureApprover maE0a WHERE maE0a.measureApprovalId = a.id) AND a.approvalStatusCode = '01') "
                        + "OR (:viewerIsPmoOrAdmin = true AND EXISTS (SELECT 1 FROM MeasureApprover maE1a WHERE maE1a.measureApprovalId = a.id) "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover maE2a WHERE maE2a.measureApprovalId = a.id AND maE2a.approvalApproverStatusCode = '00') "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover maE3a WHERE maE3a.measureApprovalId = a.id AND maE3a.approvalApproverStatusCode <> '01'))"
                        + ")";
        String viewerApprovedExists =
                "EXISTS (SELECT 1 FROM MeasureApprover mv0 WHERE mv0.measureApprovalId = a.id AND mv0.approvalApproverStatusCode = '01' AND mv0.actualApproverId = :contextUserId)";
        String maxViewerApprovedInList =
                "EXISTS (SELECT 1 FROM MeasureApprover mav WHERE mav.measureApprovalId = a.id AND mav.approvalApproverStatusCode = '01' AND mav.actualApproverId = :contextUserId "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover mav2 WHERE mav2.measureApprovalId = a.id AND mav2.approvalApproverStatusCode = '01' AND mav2.actualApproverId = :contextUserId AND mav2.approvalOrder > mav.approvalOrder) "
                        + "AND coalesce(mav.actualApproverId, mav.approverId) IN :approverIds)";
        String lastApprovedInList =
                "EXISTS (SELECT 1 FROM MeasureApprover mal WHERE mal.measureApprovalId = a.id AND mal.approvalApproverStatusCode = '01' "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover mal2 WHERE mal2.measureApprovalId = a.id AND mal2.approvalApproverStatusCode = '01' AND mal2.approvalOrder > mal.approvalOrder) "
                        + "AND coalesce(mal.actualApproverId, mal.approverId) IN :approverIds)";
        String currentRequestMaxInList =
                "EXISTS (SELECT 1 FROM MeasureApprover mac WHERE mac.measureApprovalId = a.id AND mac.approvalApproverStatusCode = '00' "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover mac2 WHERE mac2.measureApprovalId = a.id AND mac2.approvalApproverStatusCode = '00' AND mac2.approvalOrder > mac.approvalOrder) "
                        + "AND coalesce(mac.actualApproverId, mac.approverId) IN :approverIds)";
        String useCurrentWaiterPath =
                "(:viewerIsPmoOrAdmin = true OR NOT (m.moduleControllerId = :contextUserId OR m.moduleLeaderId = :contextUserId))";
        String controllerOrLeaderOnMeasure =
                "(m.moduleControllerId = :contextUserId OR m.moduleLeaderId = :contextUserId)";
        String cancelledFallbackInList =
                "(a.approvalStatusCode = '04' AND NOT EXISTS (SELECT 1 FROM MeasureApprover mr0 WHERE mr0.measureApprovalId = a.id AND mr0.approvalApproverStatusCode = '00') "
                        + "AND EXISTS (SELECT 1 FROM MeasureApprover mcx WHERE mcx.measureApprovalId = a.id AND mcx.approvalApproverStatusCode = '03' "
                        + "AND NOT EXISTS (SELECT 1 FROM MeasureApprover mcx2 WHERE mcx2.measureApprovalId = a.id AND mcx2.approvalApproverStatusCode = '03' AND mcx2.approvalOrder > mcx.approvalOrder) "
                        + "AND coalesce(mcx.actualApproverId, mcx.approverId) IN :approverIds))";

        return "("
                + "(" + effFullApproved + " AND ((" + viewerApprovedExists + " AND " + maxViewerApprovedInList + ") OR (NOT " + viewerApprovedExists + " AND " + lastApprovedInList + "))) "
                + "OR (NOT " + effFullApproved + " AND " + useCurrentWaiterPath + " AND " + currentRequestMaxInList + ") "
                + "OR (NOT " + effFullApproved + " AND :viewerIsPmoOrAdmin = false AND " + controllerOrLeaderOnMeasure + " AND ((" + viewerApprovedExists + " AND " + maxViewerApprovedInList + ") OR (NOT " + viewerApprovedExists + " AND " + currentRequestMaxInList + "))) "
                + "OR " + cancelledFallbackInList
                + ")";
    }

    @Override
    public Page<MeasureApproval> findAll(Pageable pageable, ApprovalListQueryFilter filter) {
        String orderBy = pageable.getSort().isSorted()
                ? pageable.getSort().stream()
                        .map(this::toOrderByClause)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("a.requestDate desc")
                : "a.requestDate desc";
        JpqlAndParams jpqlAndParams = buildJpqlAndParams(filter, orderBy);
        TypedQuery<MeasureApproval> query = entityManager.createQuery(jpqlAndParams.jpql(), MeasureApproval.class);
        jpqlAndParams.params().forEach(query::setParameter);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        List<MeasureApproval> content = query.getResultList();
        long total = countByFilter(jpqlAndParams.jpql(), jpqlAndParams.params());
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public List<MeasureApproval> findAllForExport(ApprovalListQueryFilter filter) {
        JpqlAndParams jpqlAndParams = buildJpqlAndParams(filter, "a.requestDate desc");
        TypedQuery<MeasureApproval> query = entityManager.createQuery(jpqlAndParams.jpql(), MeasureApproval.class);
        jpqlAndParams.params().forEach(query::setParameter);
        return query.getResultList();
    }

    /** JPQL 문자열과 파라미터 맵. */
    private record JpqlAndParams(String jpql, Map<String, Object> params) {}

    private JpqlAndParams buildJpqlAndParams(ApprovalListQueryFilter filter, String orderBy) {
        if (filter == null || filter.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Map<String, Object> params = new HashMap<>();
        params.put("businessId", filter.getBusinessId());
        params.put("requestCancelledStatus", ComApprovalStatusCode.CANCELLED.getCode());
        params.put("approvalCancelledStatus", ComApprovalStatusCode.APPROVAL_CANCELLED.getCode());
        params.put("droppedMeasureStatus", ComMeasureStatusCode.DROP.getCode());
        StringBuilder jpql = new StringBuilder(
                "select distinct a from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "left join MeasureLevelApproval la on la.measureApprovalId = a.id and a.approvalTypeCode = '00' " +
                        "where m.nodeBusinessId = :businessId " +
                        "and m.isActive = true " +
                        "and m.measureStatusCode <> :droppedMeasureStatus " +
                        "and a.approvalStatusCode <> :requestCancelledStatus ");
        if (filter.getContextUserId() != null) {
            params.put("approverApprovalCancelledStatus", ComApprovalApproverStatusCode.APPROVAL_CANCELLED.getCode());
            params.put("cancelledByViewerId", filter.getContextUserId());
            jpql.append("and ( a.approvalStatusCode <> :approvalCancelledStatus " +
                    "or exists (select 1 from MeasureApprover acan where acan.measureApprovalId = a.id " +
                    "and acan.approvalApproverStatusCode = :approverApprovalCancelledStatus " +
                    "and acan.actualApproverId = :cancelledByViewerId) ) ");
        } else {
            jpql.append("and a.approvalStatusCode <> :approvalCancelledStatus ");
        }
        if (filter.isRestrictToMyMeasures() && filter.getContextUserId() != null) {
            jpql.append(" and ( " +
                    " (m.boardCoachId = :contextUserId) " +
                    " or (m.measureOwnerId = :contextUserId and (m.moduleControllerId is null or m.moduleControllerId <> :contextUserId) and (m.moduleLeaderId is null or m.moduleLeaderId <> :contextUserId)) " +
                    " or (m.moduleControllerId = :contextUserId and ( " +
                    "exists (select 1 from MeasureApprover apc where apc.measureApprovalId = a.id and apc.approvalApproverStatusCode = '00' and apc.approvalOrder in (1, 2, 3)) " +
                    "or (a.approvalStatusCode = :approvalCancelledStatus and exists (select 1 from MeasureApprover apcx where apcx.measureApprovalId = a.id and apcx.approvalApproverStatusCode = :approverApprovalCancelledStatus and (apcx.actualApproverId = :contextUserId or apcx.approverId = :contextUserId))) " +
                    ")) " +
                    " or (m.moduleLeaderId = :contextUserId and ( " +
                    "exists (select 1 from MeasureApprover apl where apl.measureApprovalId = a.id and apl.approvalApproverStatusCode = '00' and apl.approvalOrder in (2, 3)) " +
                    "or (a.approvalStatusCode = :approvalCancelledStatus and exists (select 1 from MeasureApprover aplx where aplx.measureApprovalId = a.id and aplx.approvalApproverStatusCode = :approverApprovalCancelledStatus and (aplx.actualApproverId = :contextUserId or aplx.approverId = :contextUserId))) " +
                    ")) " +
                    ") ");
            params.put("contextUserId", filter.getContextUserId());
        }
        if (filter.getMeasureIds() != null && !filter.getMeasureIds().isEmpty()) {
            jpql.append(" and m.id in :measureIds ");
            params.put("measureIds", filter.getMeasureIds());
        }
        if (filter.getMeasureOwnerIds() != null && !filter.getMeasureOwnerIds().isEmpty()) {
            jpql.append(" and m.measureOwnerId in :measureOwnerIds ");
            params.put("measureOwnerIds", filter.getMeasureOwnerIds());
        }
        if (filter.getApproverIds() != null && !filter.getApproverIds().isEmpty()) {
            params.put("viewerIsPmoOrAdmin", filter.isViewerIsPmoOrAdmin());
            params.put("contextUserId", filter.getContextUserId());
            jpql.append(" and ").append(displayApproverMatchesApproverIdsConditionJpql()).append(" ");
            params.put("approverIds", filter.getApproverIds());
        }
        List<String> typeCodes = filter.getApprovalTypeCodes() != null
                ? filter.getApprovalTypeCodes().stream().map(String::trim).filter(s -> !s.isBlank()).toList()
                : List.of();
        if (!typeCodes.isEmpty()) {
            jpql.append(" and a.approvalTypeCode in :approvalTypeCodes ");
            params.put("approvalTypeCodes", typeCodes);
        }
        List<String> statusCodes = filter.getApprovalStatusCodes() != null
                ? filter.getApprovalStatusCodes().stream().map(String::trim).filter(s -> !s.isBlank()).toList()
                : List.of();
        if (!statusCodes.isEmpty()) {
            params.put("viewerIsPmoOrAdmin", filter.isViewerIsPmoOrAdmin());
            params.put("contextUserId", filter.getContextUserId());
            jpql.append(" and (").append(displayApprovalStatusForListJpql()).append(") in :approvalStatusCodes ");
            params.put("approvalStatusCodes", statusCodes);
        }
        if (filter.getMeasureLevelCodes() != null && !filter.getMeasureLevelCodes().isEmpty()) {
            List<String> levelCodes = filter.getMeasureLevelCodes().stream().map(String::trim).filter(s -> !s.isBlank()).toList();
            if (!levelCodes.isEmpty()) {
                jpql.append(" and a.measureLevelCode in :measureLevelCodes ");
                params.put("measureLevelCodes", levelCodes);
            }
        }
        if (filter.getYear() != null) {
            jpql.append(" and m.startYear <= :year and (m.endYear is null or m.endYear >= :year) ");
            params.put("year", filter.getYear());
        }
        if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
            jpql.append(" and (");
            jpql.append(" lower(m.name) like :keyword ");
            jpql.append(" or lower(m.trackingId) like :keyword ");
            if (filter.getKeywordOwnerIds() != null && !filter.getKeywordOwnerIds().isEmpty()) {
                jpql.append(" or m.measureOwnerId in :keywordOwnerIds ");
                params.put("keywordOwnerIds", filter.getKeywordOwnerIds());
            }
            jpql.append(") ");
            params.put("keyword", "%" + filter.getKeyword().trim().toLowerCase() + "%");
        }
        jpql.append(" order by ").append(orderBy);
        return new JpqlAndParams(jpql.toString(), params);
    }

    private String toOrderByClause(Sort.Order order) {
        String direction = order.getDirection().name().toLowerCase();
        String property = order.getProperty();
        String expression = switch (property) {
            case "requestDate" -> "a.requestDate";
            case "measureId", "measureTrackingId" -> "m.trackingId";
            case "measureName" -> "m.name";
            case "department" -> "m.departmentCode";
            case "measureLevelCode" -> "a.measureLevelCode";
            case "approvalTypeCode" ->
                    "case a.approvalTypeCode when '00' then 3 when '01' then 2 when '02' then 1 else 0 end";
            default -> throw new CustomApiException(BaseErrorCode.INVALID_ORDER_BY);
        };
        return expression + " " + direction;
    }

    /** 동일 조건의 전체 건수 조회. order by 구간을 제거한 JPQL로 count(distinct a) 실행 */
    private long countByFilter(String jpqlWithOrder, Map<String, Object> params) {
        String countJpql = "select count(distinct a) " + jpqlWithOrder.substring(jpqlWithOrder.indexOf("from"), jpqlWithOrder.indexOf(" order by"));
        TypedQuery<Long> countQuery = entityManager.createQuery(countJpql, Long.class);
        params.forEach(countQuery::setParameter);
        Long total = countQuery.getSingleResult();
        return total != null ? total : 0L;
    }

    @Override
    public long countPendingApprovalsForApprover(Long businessId, Integer year, Long approverUserId) {
        if (businessId == null || year == null || approverUserId == null) {
            return 0L;
        }
        String jpql =
                "select count(distinct a) from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "where m.nodeBusinessId = :businessId " +
                        "and m.isActive = true " +
                        "and m.measureStatusCode <> :droppedMeasureStatus " +
                        "and m.startYear <= :year and (m.endYear is null or m.endYear >= :year) " +
                        "and a.approvalStatusCode = '00' " +
                        "and exists (select 1 from MeasureApprover ap where ap.measureApprovalId = a.id " +
                        "and ap.approvalApproverStatusCode = '00' and ap.approverId = :approverUserId)";
        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class);
        query.setParameter("businessId", businessId);
        query.setParameter("droppedMeasureStatus", ComMeasureStatusCode.DROP.getCode());
        query.setParameter("year", year);
        query.setParameter("approverUserId", approverUserId);
        Long result = query.getSingleResult();
        return result != null ? result : 0L;
    }
}
