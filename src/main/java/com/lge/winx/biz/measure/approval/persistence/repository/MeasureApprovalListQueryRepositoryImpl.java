package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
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
 * <p>
 * JPQL로 MeasureApproval + NodeMeasure + MeasureLevelApproval(레벨상향 시) 조인 후,
 * 필터 조건에 따라 페이징 조회. 승인상태(요청취소 02 포함)는 필터로만 제한하며 별도 제외 없음.
 * </p>
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalListQueryRepositoryImpl implements MeasureApprovalListQueryRepository {

    private final EntityManager entityManager;

    @Override
    public Page<MeasureApproval> findAll(Pageable pageable, ApprovalListQueryFilter filter) {
        // businessId 있으면 NodeMeasure를 businessId로 필터한 뒤 조인 (조인 대상 축소)
        boolean filterByBusiness = filter != null && filter.getBusinessId() != null;
        String measureJoin = filterByBusiness
                ? "inner join NodeMeasure m on a.nodeMeasureId = m.id and m.nodeBusinessId = :businessId "
                : "left join NodeMeasure m on a.nodeMeasureId = m.id ";
        StringBuilder jpql = new StringBuilder(
                "select distinct a from MeasureApproval a " +
                        measureJoin +
                        "left join MeasureLevelApproval la on la.measureApprovalId = a.id and a.approvalTypeCode = '00' " +
                        "where 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (filter != null) {
            if (filter.getBusinessId() != null) {
                params.put("businessId", filter.getBusinessId());
            }
            if (filter.isRestrictToMyMeasures() && filter.getContextUserId() != null) {
                jpql.append(" and (m.measureOwnerId = :contextUserId or m.moduleLeaderId = :contextUserId or m.moduleControllerId = :contextUserId) ");
                params.put("contextUserId", filter.getContextUserId());
            }
            if (filter.getMeasureIds() != null && !filter.getMeasureIds().isEmpty()) {
                jpql.append(" and m.id in :measureIds ");
                params.put("measureIds", filter.getMeasureIds());
            }
            List<String> measureNames = filter.getMeasureNames() != null
                    ? filter.getMeasureNames().stream().map(String::trim).filter(s -> !s.isBlank()).toList()
                    : List.of();
            if (!measureNames.isEmpty()) {
                StringBuilder nameOr = new StringBuilder(" and (");
                for (int i = 0; i < measureNames.size(); i++) {
                    if (i > 0) nameOr.append(" or ");
                    String paramName = "measureName" + i;
                    nameOr.append("lower(m.name) like lower(concat('%', :").append(paramName).append(", '%'))");
                    params.put(paramName, measureNames.get(i));
                }
                nameOr.append(") ");
                jpql.append(nameOr);
            }
            if (filter.getMeasureOwnerIds() != null && !filter.getMeasureOwnerIds().isEmpty()) {
                jpql.append(" and m.measureOwnerId in :measureOwnerIds ");
                params.put("measureOwnerIds", filter.getMeasureOwnerIds());
            }
            if (filter.getApproverIds() != null && !filter.getApproverIds().isEmpty()) {
                jpql.append(" and exists (select 1 from MeasureApprover ap where ap.measureApprovalId = a.id and ap.approvalApproverStatusCode = '00' and ap.approverId in :approverIds) ");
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
                    jpql.append(" and (la.fromMeasureLevelCode in :measureLevelCodes or la.toMeasureLevelCode in :measureLevelCodes) ");
                    params.put("measureLevelCodes", levelCodes);
                }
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
}
