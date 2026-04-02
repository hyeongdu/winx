package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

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

        QMeasureSubmission measureSubmission = QMeasureSubmission.measureSubmission;

        List<Tuple> tuples = queryFactory
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeMeasure.isActive,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.pmoId,
                        nodeMeasure.moduleLeaderId,
                        nodeMeasure.moduleControllerId,
                        measureSubmission.id)
                .from(nodeMeasure)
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
                    tuple.get(nodeMeasure.pmoId),
                    tuple.get(nodeMeasure.moduleLeaderId),
                    tuple.get(nodeMeasure.moduleControllerId),
                    tuple.get(measureSubmission.id) != null));
        }
        return rows;
    }
}
