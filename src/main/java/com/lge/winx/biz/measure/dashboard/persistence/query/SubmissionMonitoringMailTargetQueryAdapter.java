package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.account.user.persistence.entity.QUser;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringMailTargetQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission;
import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SubmissionMonitoringMailTargetQueryAdapter implements SubmissionMonitoringMailTargetQueryPort {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<SubmissionMonitoringMailTargetRow> findMailTargets(Long businessId, List<Long> nodeMeasureIds, int year, int month) {
        if (nodeMeasureIds == null || nodeMeasureIds.isEmpty()) {
            return List.of();
        }

        QUser owner = new QUser("owner");
        QUser pmo = new QUser("pmo");
        QUser moduleLeader = new QUser("moduleLeader");
        QUser moduleController = new QUser("moduleController");
        QMeasureSubmission measureSubmission = QMeasureSubmission.measureSubmission;

        List<Tuple> tuples = queryFactory
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeMeasure.isActive,
                        nodeMeasure.measureOwnerId,
                        owner.email,
                        pmo.email,
                        moduleLeader.email,
                        moduleController.email,
                        measureSubmission.id)
                .from(nodeMeasure)
                .leftJoin(owner).on(owner.id.eq(nodeMeasure.measureOwnerId), owner.isActive.isTrue())
                .leftJoin(pmo).on(pmo.id.eq(nodeMeasure.pmoId), pmo.isActive.isTrue())
                .leftJoin(moduleLeader).on(moduleLeader.id.eq(nodeMeasure.moduleLeaderId), moduleLeader.isActive.isTrue())
                .leftJoin(moduleController).on(
                        moduleController.id.eq(nodeMeasure.moduleControllerId),
                        moduleController.isActive.isTrue())
                .leftJoin(measureSubmission).on(
                        measureSubmission.nodeMeasureId.eq(nodeMeasure.id),
                        measureSubmission.year.eq(year),
                        measureSubmission.month.eq(month))
                .where(
                        nodeMeasure.nodeBusinessId.eq(businessId),
                        nodeMeasure.id.in(nodeMeasureIds))
                .fetch();

        List<SubmissionMonitoringMailTargetRow> rows = new ArrayList<>();
        for (Tuple tuple : tuples) {
            rows.add(new SubmissionMonitoringMailTargetRow(
                    tuple.get(nodeMeasure.id),
                    tuple.get(nodeMeasure.trackingId),
                    tuple.get(nodeMeasure.isActive),
                    tuple.get(nodeMeasure.measureOwnerId),
                    tuple.get(owner.email),
                    tuple.get(pmo.email),
                    tuple.get(moduleLeader.email),
                    tuple.get(moduleController.email),
                    tuple.get(measureSubmission.id) != null));
        }
        return rows;
    }
}
