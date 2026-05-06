package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureOwnerTransferApprovalQueryRepositoryImpl implements MeasureOwnerTransferApprovalQueryRepository {

    private final EntityManager entityManager;

    @Override
    public List<MeasureApproval> findForOwnerTransferInfo(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwnerId) {
        if (measureIds == null || measureIds.isEmpty()) {
            return Collections.emptyList();
        }
        StringBuilder jpql = new StringBuilder(
                "select a from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "where m.nodeBusinessId = :businessId " +
                        "and a.approvalTypeCode = :approvalTypeCode " +
                        "and m.id in :measureIds ");
        if (measureOwnerId != null) {
            jpql.append("and m.measureOwnerId = :measureOwnerId ");
        }
        jpql.append("order by a.requestDate desc");

        TypedQuery<MeasureApproval> query = entityManager.createQuery(jpql.toString(), MeasureApproval.class);
        query.setParameter("businessId", businessId);
        query.setParameter("approvalTypeCode", approvalTypeCode);
        query.setParameter("measureIds", measureIds);
        if (measureOwnerId != null) {
            query.setParameter("measureOwnerId", measureOwnerId);
        }
        return query.getResultList();
    }

    @Override
    public List<OwnerTransferRequestItemDto> findRequestOwnerTransfer(Long businessId, Long measureOwnerId) {
        StringBuilder jpql = new StringBuilder(
                "select new com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto(" +
                        "a.id, m.id, m.trackingId, m.name, m.measureOwnerId, " +
                        "(select ota.toOwnerId from MeasureOwnerTransferApproval ota where ota.measureApprovalId = a.id), " +
                        "a.requestDate, m.nodeBusinessId, m.isSecure) " +
                        "from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "where m.nodeBusinessId = :businessId " +
                        "and m.isActive = true " +
                        "and a.approvalTypeCode = '02' " +
                        "and a.approvalStatusCode = '00' ");
        if (measureOwnerId != null) {
            jpql.append("and m.measureOwnerId = :measureOwnerId ");
        }
        jpql.append("order by a.requestDate desc");

        var query = entityManager.createQuery(jpql.toString(), OwnerTransferRequestItemDto.class);
        query.setParameter("businessId", businessId);
        if (measureOwnerId != null) {
            query.setParameter("measureOwnerId", measureOwnerId);
        }
        return query.getResultList();
    }

    @Override
    public Optional<OwnerTransferRequestItemDto> findRequestOwnerTransferByApprovalId(Long approvalId) {
        if (approvalId == null) {
            return Optional.empty();
        }
        String jpql =
                "select new com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto(" +
                        "a.id, m.id, m.trackingId, m.name, m.measureOwnerId, " +
                        "(select ota.toOwnerId from MeasureOwnerTransferApproval ota where ota.measureApprovalId = a.id), " +
                        "a.requestDate, m.nodeBusinessId, m.isSecure) " +
                        "from MeasureApproval a " +
                        "inner join NodeMeasure m on a.nodeMeasureId = m.id " +
                        "where a.id = :approvalId " +
                        "and m.isActive = true " +
                        "and a.approvalTypeCode = '02' " +
                        "and a.approvalStatusCode = '00'";
        var query = entityManager.createQuery(jpql, OwnerTransferRequestItemDto.class);
        query.setParameter("approvalId", approvalId);
        List<OwnerTransferRequestItemDto> list = query.getResultList();
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }
}
