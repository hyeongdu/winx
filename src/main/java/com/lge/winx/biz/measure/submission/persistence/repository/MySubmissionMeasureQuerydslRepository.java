package com.lge.winx.biz.measure.submission.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MySubmissionMeasureQuerydslRepository {

        private final JPAQueryFactory queryFactory;

        /**
         * 주어진 Measure ID 목록 중, 제출 이력(MeasureSubmission)이 한 건이라도 존재하는 Measure ID Set 반환
         */
        public Set<Long> findSubmittedMeasureIds(List<Long> measureIds) {
                if (measureIds == null || measureIds.isEmpty()) {
                        return new HashSet<>();
                }

                QMeasureSubmission measureSubmission = QMeasureSubmission.measureSubmission;

                List<Long> submittedIds = queryFactory
                                .select(measureSubmission.nodeMeasureId)
                                .from(measureSubmission)
                                .where(measureSubmission.nodeMeasureId.in(measureIds))
                                .groupBy(measureSubmission.nodeMeasureId) // 중복 제거를 위해 group by
                                .fetch();

                return new HashSet<>(submittedIds);
        }
}
