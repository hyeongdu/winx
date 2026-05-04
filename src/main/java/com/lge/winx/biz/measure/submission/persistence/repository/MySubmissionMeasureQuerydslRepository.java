package com.lge.winx.biz.measure.submission.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure;
import com.lge.winx.biz.measure.submission.persistence.dto.MySubmissionMeasureDto;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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

                QMeasureSubmission ms = QMeasureSubmission.measureSubmission;

                List<Long> submittedIds = queryFactory
                                .select(ms.nodeMeasureId)
                                .from(ms)
                                .where(ms.nodeMeasureId.in(measureIds))
                                .groupBy(ms.nodeMeasureId)
                                .fetch();

                return new HashSet<>(submittedIds);
        }

        /**
         * 특정 Owner의 Measure 목록을 LEFT JOIN MeasureSubmission(year/month)으로 조회.
         * sortBy 미지정 시 기본 정렬: isSubmitted ASC, id DESC.
         */
        public Page<MySubmissionMeasureDto> findPageByOwnerAndBusinessOrderBySubmission(
                        Long ownerId, Long businessId, String statusCode, List<String> levelCodes,
                        String search, int year, int month, Integer yearFilter, String sort, Pageable pageable) {

                QNodeMeasure nm = QNodeMeasure.nodeMeasure;
                QMeasureSubmission ms = new QMeasureSubmission("ms");
                BooleanExpression searchCond = toSearchCondition(search, nm);

                List<MySubmissionMeasureDto> content = queryFactory
                                .select(toDto(nm, ms))
                                .from(nm)
                                .leftJoin(ms).on(ms.nodeMeasureId.eq(nm.id), ms.year.eq(year), ms.month.eq(month))
                                .where(
                                        nm.measureOwnerId.eq(ownerId),
                                        nm.nodeBusinessId.eq(businessId),
                                        nm.measureStatusCode.eq(statusCode),
                                        nm.measureLevelCode.in(levelCodes),
                                        nm.isActive.isTrue(),
                                        searchCond,
                                        toYearFilterCondition(yearFilter, nm))
                                .orderBy(buildOrder(sort, nm, ms))
                                .offset(pageable.getOffset())
                                .limit(pageable.getPageSize())
                                .fetch();

                long total = countByOwner(ownerId, businessId, statusCode, levelCodes, searchCond, yearFilter, nm);
                return new PageImpl<>(content, pageable, total);
        }

        /**
         * PMO/ADMIN — Business 전체 Measure 목록을 LEFT JOIN MeasureSubmission(year/month)으로 조회.
         * sortBy 미지정 시 기본 정렬: isSubmitted ASC, id DESC.
         */
        public Page<MySubmissionMeasureDto> findPageByBusinessOrderBySubmission(
                        Long businessId, String statusCode, List<String> levelCodes,
                        String search, int year, int month, Integer yearFilter, String sort, Pageable pageable) {

                QNodeMeasure nm = QNodeMeasure.nodeMeasure;
                QMeasureSubmission ms = new QMeasureSubmission("ms");
                BooleanExpression searchCond = toSearchCondition(search, nm);

                List<MySubmissionMeasureDto> content = queryFactory
                                .select(toDto(nm, ms))
                                .from(nm)
                                .leftJoin(ms).on(ms.nodeMeasureId.eq(nm.id), ms.year.eq(year), ms.month.eq(month))
                                .where(
                                        nm.nodeBusinessId.eq(businessId),
                                        nm.measureStatusCode.eq(statusCode),
                                        nm.measureLevelCode.in(levelCodes),
                                        nm.isActive.isTrue(),
                                        searchCond,
                                        toYearFilterCondition(yearFilter, nm))
                                .orderBy(buildOrder(sort, nm, ms))
                                .offset(pageable.getOffset())
                                .limit(pageable.getPageSize())
                                .fetch();

                long total = countByBusiness(businessId, statusCode, levelCodes, searchCond, yearFilter, nm);
                return new PageImpl<>(content, pageable, total);
        }

        public int findDefaultSortPageOf(Long measureId, String trackingId, Long ownerId, Long businessId,
                        String statusCode, List<String> levelCodes, String search, int year, int month, Integer yearFilter, int pageSize) {

                QNodeMeasure nm = QNodeMeasure.nodeMeasure;
                QMeasureSubmission ms = new QMeasureSubmission("ms");

                BooleanExpression idCond = measureId != null
                                ? nm.id.eq(measureId)
                                : nm.trackingId.eq(trackingId);
                BooleanExpression ownerCond = ownerId != null ? nm.measureOwnerId.eq(ownerId) : null;
                BooleanExpression searchCond = toSearchCondition(search, nm);
                BooleanExpression yearFilterCond = toYearFilterCondition(yearFilter, nm);

                // Step 1: 대상 measure가 결과셋에 존재하는지 확인 & regDtm 조회
                Tuple target = queryFactory
                                .select(nm.id, ms.regDtm)
                                .from(nm)
                                .leftJoin(ms).on(ms.nodeMeasureId.eq(nm.id), ms.year.eq(year), ms.month.eq(month))
                                .where(idCond, nm.nodeBusinessId.eq(businessId),
                                                nm.measureStatusCode.eq(statusCode),
                                                nm.measureLevelCode.in(levelCodes),
                                                nm.isActive.isTrue(), ownerCond, searchCond, yearFilterCond)
                                .fetchOne();

                if (target == null) return 0;

                LocalDateTime targetRegDtm = target.get(ms.regDtm);

                Long targetId = target.get(nm.id);

                // Step 2: 기본 정렬(regDtm DESC, id DESC)에서 대상보다 앞에 오는 행 수 계산
                BooleanExpression precedesTarget = targetRegDtm != null
                                ? ms.regDtm.gt(targetRegDtm)
                                : ms.regDtm.isNotNull()
                                                .or(ms.regDtm.isNull().and(nm.id.gt(targetId)));

                long rank = Optional.ofNullable(
                                queryFactory.select(nm.count())
                                                .from(nm)
                                                .leftJoin(ms).on(ms.nodeMeasureId.eq(nm.id), ms.year.eq(year),
                                                                ms.month.eq(month))
                                                .where(nm.nodeBusinessId.eq(businessId),
                                                                nm.measureStatusCode.eq(statusCode),
                                                                nm.measureLevelCode.in(levelCodes),
                                                                nm.isActive.isTrue(), ownerCond, searchCond,
                                                                yearFilterCond, precedesTarget)
                                                .fetchOne())
                                .orElse(0L);

                return (int) (rank / pageSize);
        }

        private OrderSpecifier<?>[] buildOrder(String sort, QNodeMeasure nm, QMeasureSubmission ms) {
                String[] parts = (sort != null ? sort : "").split(",");
                String field = parts.length > 0 ? parts[0].trim() : "isSubmitted";
                boolean desc = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");

                ComparableExpressionBase<?> primary = switch (field) {
                        case "trackingId" -> nm.trackingId;
                        case "measureName" -> nm.name;
                        default -> ms.regDtm;
                };

                if (!"trackingId".equals(field) && !"measureName".equals(field)) {
                        return new OrderSpecifier[]{
                                desc ? primary.desc() : primary.asc(),
                                nm.id.desc()
                        };
                }
                return new OrderSpecifier[]{desc ? primary.desc() : primary.asc()};
        }

        private com.querydsl.core.types.ConstructorExpression<MySubmissionMeasureDto> toDto(
                        QNodeMeasure nm, QMeasureSubmission ms) {
                return Projections.constructor(MySubmissionMeasureDto.class,
                                nm.id,
                                nm.trackingId,
                                nm.name,
                                nm.measureStatusCode,
                                nm.measureLevelCode,
                                nm.isSecure.coalesce(false),
                                ms.id.isNotNull(),
                                ms.id,
                                ms.comment);
        }

        private BooleanExpression toSearchCondition(String search, QNodeMeasure nm) {
                if (search == null || search.isBlank()) return null;
                return nm.name.containsIgnoreCase(search).or(nm.trackingId.containsIgnoreCase(search));
        }

        private long countByOwner(Long ownerId, Long businessId, String statusCode,
                        List<String> levelCodes, BooleanExpression searchCond, Integer yearFilter, QNodeMeasure nm) {
                return Optional.ofNullable(
                                queryFactory.select(nm.count()).from(nm)
                                                .where(
                                                        nm.measureOwnerId.eq(ownerId),
                                                        nm.nodeBusinessId.eq(businessId),
                                                        nm.measureStatusCode.eq(statusCode),
                                                        nm.measureLevelCode.in(levelCodes),
                                                        nm.isActive.isTrue(),
                                                        searchCond,
                                                        toYearFilterCondition(yearFilter, nm))
                                                .fetchOne())
                                .orElse(0L);
        }

        private long countByBusiness(Long businessId, String statusCode,
                        List<String> levelCodes, BooleanExpression searchCond, Integer yearFilter, QNodeMeasure nm) {
                return Optional.ofNullable(
                                queryFactory.select(nm.count()).from(nm)
                                                .where(
                                                        nm.nodeBusinessId.eq(businessId),
                                                        nm.measureStatusCode.eq(statusCode),
                                                        nm.measureLevelCode.in(levelCodes),
                                                        nm.isActive.isTrue(),
                                                        searchCond,
                                                        toYearFilterCondition(yearFilter, nm))
                                                .fetchOne())
                                .orElse(0L);
        }

        private BooleanExpression toYearFilterCondition(Integer year, QNodeMeasure nm) {
                if (year == null) return null;
                return nm.startYear.isNull()
                                .or(nm.endYear.isNull())
                                .or(nm.startYear.loe(year).and(nm.endYear.goe(year)));
        }
}
