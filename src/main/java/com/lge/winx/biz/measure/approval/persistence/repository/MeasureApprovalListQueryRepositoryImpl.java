package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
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
import org.springframework.stereotype.Repository;

/**
 * 승인 목록 동적 조회 구현.
 * JPQL로 MeasureApproval + NodeMeasure + MeasureLevelApproval(레벨상향 시) 조인 후,
 * 필터 조건에 따라 페이징 조회.
 * <p>
 * restrictToMyMeasures 시 역할별 단계 가시성: 2번째 승인자(Leader)는 1번(Controller) 승인 전엔 목록·count에 안 뜨도록
 * 현재 차례 승인자(ap)를 left join 하여 controller=order 1만, leader=order 2만 조회.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalListQueryRepositoryImpl implements MeasureApprovalListQueryRepository {

    private final EntityManager entityManager;

    @Override
    public Page<MeasureApproval> findAll(Pageable pageable, ApprovalListQueryFilter filter) {
        if (filter == null || filter.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Map<String, Object> params = new HashMap<>();
        params.put("businessId", filter.getBusinessId());

        // 조회 조건: measure는 반드시 파라미터 businessId 소속으로 한정 (m.nodeBusinessId = :businessId)
        // MeasureLevelApproval은 레벨상향(00)일 때만 존재하므로 LEFT JOIN (DROP·권한이관도 목록에 포함)
        // 현재 차례 승인자(REQUEST): 역할별로 "지금 내가 볼 수 있는 단계"만 조회·count에 포함
        StringBuilder jpql = new StringBuilder(
                "select distinct a from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "left join MeasureLevelApproval la on la.measureApprovalId = a.id and a.approvalTypeCode = '00' " +
                        "left join MeasureApprover ap on ap.measureApprovalId = a.id and ap.approvalApproverStatusCode = '00' " +
                        "where m.nodeBusinessId = :businessId ");
        if (filter != null) {
            // admin/pmo 제외 시: controller=1·2·3·완료, leader=2·3·완료. (한 measure에서 controller/leader/board_coach 중 두 role 동시 보유 불가)
            if (filter.isRestrictToMyMeasures() && filter.getContextUserId() != null) {
                jpql.append(" and ( " +
                        " (m.boardCoachId = :contextUserId) " +
                        " or (m.measureOwnerId = :contextUserId and (m.moduleControllerId is null or m.moduleControllerId <> :contextUserId) and (m.moduleLeaderId is null or m.moduleLeaderId <> :contextUserId)) " +
                        " or (m.moduleControllerId = :contextUserId and (ap.id is null or ap.approvalOrder in (1, 2, 3))) " +
                        " or (m.moduleLeaderId = :contextUserId and (ap.id is null or ap.approvalOrder in (2, 3))) " +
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
            // 승인자 필터: 현재 승인대기(00)에서 내가 차례이거나, 이미 승인한(01) 건에서 내가 actualApprover
            if (filter.getApproverIds() != null && !filter.getApproverIds().isEmpty()) {
                jpql.append(" and exists (select 1 from MeasureApprover ap where ap.measureApprovalId = a.id and ( " +
                        " (ap.approvalApproverStatusCode = '00' and ap.approverId in :approverIds) " +
                        " or (ap.approvalApproverStatusCode = '01' and ap.actualApproverId in :approverIds) " +
                        " )) ");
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
                jpql.append(" and a.approvalStatusCode in :approvalStatusCodes ");
                params.put("approvalStatusCodes", statusCodes);
            }
            if (filter.getMeasureLevelCodes() != null && !filter.getMeasureLevelCodes().isEmpty()) {
                List<String> levelCodes = filter.getMeasureLevelCodes().stream().map(String::trim).filter(s -> !s.isBlank()).toList();
                if (!levelCodes.isEmpty()) {
                    jpql.append(" and a.measureLevelCode in :measureLevelCodes ");
                    params.put("measureLevelCodes", levelCodes);
                }
            }
            // 연도 필터: 해당 연도가 measure의 [startYear, endYear]에 포함되면 해당 measure 포함
            if (filter.getYear() != null) {
                jpql.append(" and m.startYear <= :year and (m.endYear is null or m.endYear >= :year) ");
                params.put("year", filter.getYear());
            }
        }

        if (pageable.getSort().isSorted()) {
            String orderBy = pageable.getSort().stream()
                    .map(o -> "a." + o.getProperty() + " " + o.getDirection().name().toLowerCase())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("a.requestDate desc");
            jpql.append(" order by ").append(orderBy);
        } else {
            jpql.append(" order by a.requestDate desc");
        }

        TypedQuery<MeasureApproval> query = entityManager.createQuery(jpql.toString(), MeasureApproval.class);
        params.forEach(query::setParameter);

        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        List<MeasureApproval> content = query.getResultList();

        long total = countByFilter(jpql.toString(), params);
        return new PageImpl<>(content, pageable, total);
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
                        "and m.startYear <= :year and (m.endYear is null or m.endYear >= :year) " +
                        "and a.approvalStatusCode = '00' " +
                        "and exists (select 1 from MeasureApprover ap where ap.measureApprovalId = a.id " +
                        "and ap.approvalApproverStatusCode = '00' and ap.approverId = :approverUserId)";
        TypedQuery<Long> query = entityManager.createQuery(jpql, Long.class);
        query.setParameter("businessId", businessId);
        query.setParameter("year", year);
        query.setParameter("approverUserId", approverUserId);
        Long result = query.getSingleResult();
        return result != null ? result : 0L;
    }
}
