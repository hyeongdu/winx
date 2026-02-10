package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.persistence.dto.DropApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.LevelUpApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.MeasureLevelDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureListApprovalInfoQueryRepositoryImpl implements MeasureListApprovalInfoQueryRepository {

    private final EntityManager entityManager;

    private static final String LEVEL_UP_JPQL_PREFIX =
            "select a.nodeMeasureId, la.toMeasureLevelCode, a.approvedDate "
                    + "from MeasureApproval a, MeasureLevelApproval la "
                    + "where la.measureApprovalId = a.id "
                    + "and a.approvalTypeCode = '00' and a.approvalStatusCode = '01' ";

    private static final String DROP_JPQL_PREFIX =
            "select a.nodeMeasureId, a.measureLevelCode, a.approvedDate "
                    + "from MeasureApproval a "
                    + "where a.approvalTypeCode = '01' and a.approvalStatusCode = '01' ";

    @Override
    public List<LevelUpApprovalRowDto> findLevelUpApprovalByMeasureIdAndToMeasureLevelCode(
            List<MeasureLevelDto> conditions) {
        if (conditions == null || conditions.isEmpty()) {
            return List.of();
        }
        int size = conditions.size();
        String pairCondition = IntStream.range(0, size)
                .mapToObj(i -> "(a.nodeMeasureId = :m" + i + " and la.toMeasureLevelCode = :c" + i + ")")
                .collect(Collectors.joining(" or "));
        TypedQuery<Object[]> q = entityManager.createQuery(
                LEVEL_UP_JPQL_PREFIX + "and (" + pairCondition + ")", Object[].class);
        for (int i = 0; i < size; i++) {
            MeasureLevelDto c = conditions.get(i);
            q.setParameter("m" + i, c.getMeasureId());
            q.setParameter("c" + i, c.getMeasureLevelCode());
        }
        return q.getResultList().stream()
                .map(row -> new LevelUpApprovalRowDto(
                        (Long) row[0],
                        (String) row[1],
                        (java.time.LocalDateTime) row[2]))
                .collect(Collectors.toList());
    }

    @Override
    public List<DropApprovalRowDto> findDropApprovalByMeasureIdAndMeasureLevelCode(
            List<MeasureLevelDto> conditions) {
        if (conditions == null || conditions.isEmpty()) {
            return List.of();
        }
        int size = conditions.size();
        String pairCondition = IntStream.range(0, size)
                .mapToObj(i -> "(a.nodeMeasureId = :m" + i + " and a.measureLevelCode = :c" + i + ")")
                .collect(Collectors.joining(" or "));
        TypedQuery<Object[]> q = entityManager.createQuery(
                DROP_JPQL_PREFIX + "and (" + pairCondition + ")", Object[].class);
        for (int i = 0; i < size; i++) {
            MeasureLevelDto c = conditions.get(i);
            q.setParameter("m" + i, c.getMeasureId());
            q.setParameter("c" + i, c.getMeasureLevelCode());
        }
        return q.getResultList().stream()
                .map(row -> new DropApprovalRowDto(
                        (Long) row[0],
                        (String) row[1],
                        (java.time.LocalDateTime) row[2]))
                .collect(Collectors.toList());
    }
}
