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
                        owner.mailAddr,
                        pmo.mailAddr,
                        moduleLeader.mailAddr,
                        moduleController.mailAddr,
                        measureSubmission.id)
                .from(nodeMeasure)
                .leftJoin(owner).on(owner.ifUserId.eq(nodeMeasure.measureOwnerId), owner.useFlag.eq("Y"))
                .leftJoin(pmo).on(pmo.ifUserId.eq(nodeMeasure.pmoId), pmo.useFlag.eq("Y"))
                .leftJoin(moduleLeader).on(moduleLeader.ifUserId.eq(nodeMeasure.moduleLeaderId), moduleLeader.useFlag.eq("Y"))
                .leftJoin(moduleController).on(
                        moduleController.ifUserId.eq(nodeMeasure.moduleControllerId),
                        moduleController.useFlag.eq("Y"))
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
                    tuple.get(owner.mailAddr),
                    tuple.get(pmo.mailAddr),
                    tuple.get(moduleLeader.mailAddr),
                    tuple.get(moduleController.mailAddr),
                    tuple.get(measureSubmission.id) != null));
        }
        return rows;
    }
}
