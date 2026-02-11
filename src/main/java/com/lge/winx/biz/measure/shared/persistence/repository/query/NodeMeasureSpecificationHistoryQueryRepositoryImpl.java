package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class NodeMeasureSpecificationHistoryQueryRepositoryImpl implements NodeMeasureSpecificationHistoryQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<SpecificationHistoryItemResponse> findSpecificationHistory(Long nodeMeasureId, Pageable pageable) {
        String from = " from NodeMeasureHistory h " +
                "join MeasureLog l on l.refHistoryId = h.id and l.nodeMeasureId = h.nodeMeasureId " +
                "join NodeMeasure m on m.id = h.nodeMeasureId ";
        String where = " where h.nodeMeasureId = :nodeMeasureId";
        String orderBy = " order by h.version desc";

        List<SpecificationHistoryItemResponse> content = entityManager.createQuery(
                        "select distinct new com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse(" +
                                "h.version, " +
                                "m.measureTypeCode, " +
                                "m.startYear, " +
                                "m.endYear, " +
                                "h.measureFrequencyCode, " +
                                "h.measureCustomizedCode, " +
                                "h.description, " +
                                "h.assumptionOfMeasure, " +
                                "h.moduleLeaderId, " +
                                "h.moduleControllerId, " +
                                "l.regDtm, " +
                                "l.regId" +
                                ")" +
                                from + where + orderBy,
                        SpecificationHistoryItemResponse.class)
                .setParameter("nodeMeasureId", nodeMeasureId)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        Long total = entityManager.createQuery(
                        "select count(distinct h.id)" + from + where,
                        Long.class)
                .setParameter("nodeMeasureId", nodeMeasureId)
                .getSingleResult();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }
}
