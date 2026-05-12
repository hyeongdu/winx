package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;
import static com.lge.winx.common.persistence.entity.QDepartment.department;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureTaskHistory;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
@RequiredArgsConstructor
public class SubmissionMonitoringQueryAdapter implements SubmissionMonitoringQueryPort {

    private static final List<String> TARGET_MEASURE_LEVEL_CODES = List.of("02", "03", "04");

    private final JPAQueryFactory queryFactory;

    @Override
    public List<ActiveModuleRow> findActiveModules(Long businessId) {
        List<Tuple> rows = queryFactory
                .select(nodeModule.id, nodeModule.name)
                .from(nodeModule)
                .where(
                        nodeModule.nodeBusinessId.eq(businessId),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .fetch();

        List<ActiveModuleRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            result.add(new ActiveModuleRow(row.get(nodeModule.id), row.get(nodeModule.name)));
        }
        return result;
    }

    @Override
    public List<ModuleRequiredCountRow> findModuleRequiredCounts(Long businessId) {
        List<Tuple> rows = baseMeasureQuery()
                .select(nodeModule.id, nodeModule.name, nodeMeasure.id.countDistinct())
                .where(baseScope(businessId))
                .groupBy(nodeModule.id, nodeModule.name)
                .fetch();

        List<ModuleRequiredCountRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            result.add(new ModuleRequiredCountRow(
                    row.get(nodeModule.id),
                    row.get(nodeModule.name),
                    row.get(nodeMeasure.id.countDistinct())));
        }
        return result;
    }

    @Override
    public List<ModuleSubmittedCountRow> findModuleSubmittedCounts(Long businessId, int year, int month) {
        QMeasureSubmission ms = QMeasureSubmission.measureSubmission;

        List<Tuple> rows = baseMeasureQuery()
                .join(ms).on(ms.nodeMeasureId.eq(nodeMeasure.id), ms.year.eq(year), ms.month.eq(month))
                .select(nodeModule.id, nodeMeasure.id.countDistinct())
                .where(baseScope(businessId))
                .groupBy(nodeModule.id)
                .fetch();

        List<ModuleSubmittedCountRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            result.add(new ModuleSubmittedCountRow(row.get(nodeModule.id), row.get(nodeMeasure.id.countDistinct())));
        }
        return result;
    }

    @Override
    public TotalSubmissionStatusRow findTotalSubmissionStatus(Long businessId, int year, int month) {
        QMeasureSubmission ms = QMeasureSubmission.measureSubmission;

        Tuple result = baseMeasureQuery()
                .leftJoin(ms).on(
                        ms.nodeMeasureId.eq(nodeMeasure.id),
                        ms.year.eq(year),
                        ms.month.eq(month))
                .where(baseScope(businessId))
                .select(
                        nodeMeasure.id.countDistinct(),
                        ms.id.countDistinct() // LEFT JOIN이므로 미제출이면 null -> 카운트 안됨
                )
                .fetchOne();

        long requiredCount = (result != null && result.get(0, Long.class) != null) ? result.get(0, Long.class) : 0L;
        long submittedCount = (result != null && result.get(1, Long.class) != null) ? result.get(1, Long.class) : 0L;

        return new TotalSubmissionStatusRow(requiredCount, submittedCount);
    }

    @Override
    public SubmissionPageResult findSubmissionPage(
            SubmissionSearchQuery query,
            int year,
            int month,
            Pageable pageable,
            String lang) {
        QMeasureSubmission msCurrent = new QMeasureSubmission("msCurrent");
        StringExpression deptNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);

        BooleanExpression submittedExists = msCurrent.id.isNotNull();
        Expression<LocalDateTime> submissionDateExpr = msCurrent.submittedDate;
        Expression<LocalDateTime> submissionRegDtmExpr = lastSubmissionSubmittedDateExpr();
        Expression<String> commentExpr = msCurrent.comment;
        Expression<LocalDateTime> ilApprovedDateExpr = ilApprovedDateExpr();
        Expression<LocalDateTime> taskLastUpdateExpr = taskLastUpdateExpr();
        Expression<LocalDateTime> potentialLastUpdateExpr = potentialLastUpdateExpr();
        Expression<LocalDateTime> lastUpdateDateExpr = lastUpdateDateExpr(taskLastUpdateExpr, potentialLastUpdateExpr);
        BooleanExpression approvalInProgressExistsExpr = approvalInProgressExists();
        NumberExpression<Integer> submissionStatusRankExpr = submissionStatusRankExpr(submittedExists);
        NumberExpression<Integer> approvalProgressRankExpr = new CaseBuilder()
                .when(approvalInProgressExistsExpr).then(0)
                .otherwise(1);

        BooleanExpression where = baseScope(query.getBusinessId())
                .and(optionalEq(nodeModule.id, query.getModuleId()))
                .and(optionalEq(nodeWorkstream.id, query.getWorkstreamId()))
                .and(optionalEq(nodeProject.id, query.getProjectId()))
                .and(optionalEq(nodeInitiative.id, query.getInitiativeId()))
                .and(optionalEq(nodeMeasure.id, query.getMeasureId()))
                .and(keywordCondition(query.getKeyword(), query.getKeywordOwnerIds(), deptNameExpr))
                .and(submissionStatusCondition(query.getSubmissionStatus(), submittedExists));

        JPAQuery<Tuple> contentQuery = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(department).on(department.code.eq(nodeMeasure.departmentCode))
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeWorkstream.name,
                        nodeMeasure.name,
                        deptNameExpr,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.measureLevelCode,
                        ilApprovedDateExpr,
                        submittedExists,
                        submissionDateExpr,
                        submissionRegDtmExpr,
                        commentExpr,
                        taskLastUpdateExpr,
                        potentialLastUpdateExpr,
                        approvalInProgressExistsExpr,
                        nodeMeasure.isSecure)
                .where(where)
                .orderBy(toOrderSpecifiers(pageable.getSort(), submissionStatusRankExpr, approvalProgressRankExpr,
                        ilApprovedDateExpr, submissionDateExpr, lastUpdateDateExpr, deptNameExpr))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize());

        List<Tuple> contentRows = contentQuery.fetch();

        Long total = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(department).on(department.code.eq(nodeMeasure.departmentCode))
                .select(nodeMeasure.id.countDistinct())
                .where(where)
                .fetchOne();

        List<SubmissionRow> rows = new ArrayList<>();
        for (Tuple row : contentRows) {
            rows.add(new SubmissionRow(
                    row.get(nodeMeasure.id),
                    row.get(nodeMeasure.trackingId),
                    row.get(nodeModule.name),
                    row.get(nodeWorkstream.name),
                    row.get(nodeMeasure.name),
                    row.get(deptNameExpr),
                    row.get(nodeMeasure.measureOwnerId),
                    null,
                    row.get(nodeMeasure.measureLevelCode),
                    row.get(ilApprovedDateExpr),
                    Boolean.TRUE.equals(row.get(submittedExists)),
                    row.get(submissionDateExpr),
                    row.get(submissionRegDtmExpr),
                    row.get(commentExpr),
                    row.get(taskLastUpdateExpr),
                    row.get(potentialLastUpdateExpr),
                    Boolean.TRUE.equals(row.get(approvalInProgressExistsExpr)),
                    row.get(nodeMeasure.isSecure)));
        }

        return new SubmissionPageResult(total == null ? 0L : total, rows);
    }

    @Override
    public List<SubmissionRow> findSubmissionList(
            SubmissionSearchQuery query,
            int year,
            int month,
            Sort sort,
            String lang) {
        QMeasureSubmission msCurrent = new QMeasureSubmission("msCurrent");
        StringExpression deptNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);

        BooleanExpression submittedExists = msCurrent.id.isNotNull();
        Expression<LocalDateTime> submissionDateExpr = msCurrent.submittedDate;
        Expression<LocalDateTime> submissionRegDtmExpr = lastSubmissionSubmittedDateExpr();
        Expression<String> commentExpr = msCurrent.comment;
        Expression<LocalDateTime> ilApprovedDateExpr = ilApprovedDateExpr();
        Expression<LocalDateTime> taskLastUpdateExpr = taskLastUpdateExpr();
        Expression<LocalDateTime> potentialLastUpdateExpr = potentialLastUpdateExpr();
        Expression<LocalDateTime> lastUpdateDateExpr = lastUpdateDateExpr(taskLastUpdateExpr, potentialLastUpdateExpr);
        BooleanExpression approvalInProgressExistsExpr = approvalInProgressExists();
        NumberExpression<Integer> submissionStatusRankExpr = submissionStatusRankExpr(submittedExists);
        NumberExpression<Integer> approvalProgressRankExpr = new CaseBuilder()
                .when(approvalInProgressExistsExpr).then(0)
                .otherwise(1);

        BooleanExpression where = baseScope(query.getBusinessId())
                .and(optionalEq(nodeModule.id, query.getModuleId()))
                .and(optionalEq(nodeWorkstream.id, query.getWorkstreamId()))
                .and(optionalEq(nodeProject.id, query.getProjectId()))
                .and(optionalEq(nodeInitiative.id, query.getInitiativeId()))
                .and(optionalEq(nodeMeasure.id, query.getMeasureId()))
                .and(keywordCondition(query.getKeyword(), query.getKeywordOwnerIds(), deptNameExpr))
                .and(submissionStatusCondition(query.getSubmissionStatus(), submittedExists));

        List<Tuple> contentRows = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(department).on(department.code.eq(nodeMeasure.departmentCode))
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeWorkstream.name,
                        nodeMeasure.name,
                        deptNameExpr,
                        nodeMeasure.measureOwnerId,
                        nodeMeasure.measureLevelCode,
                        ilApprovedDateExpr,
                        submittedExists,
                        submissionDateExpr,
                        submissionRegDtmExpr,
                        commentExpr,
                        taskLastUpdateExpr,
                        potentialLastUpdateExpr,
                        approvalInProgressExistsExpr,
                        nodeMeasure.isSecure)
                .where(where)
                .orderBy(toOrderSpecifiers(sort, submissionStatusRankExpr, approvalProgressRankExpr,
                        ilApprovedDateExpr, submissionDateExpr, lastUpdateDateExpr, deptNameExpr))
                .fetch();

        List<SubmissionRow> rows = new ArrayList<>();
        for (Tuple row : contentRows) {
            rows.add(new SubmissionRow(
                    row.get(nodeMeasure.id),
                    row.get(nodeMeasure.trackingId),
                    row.get(nodeModule.name),
                    row.get(nodeWorkstream.name),
                    row.get(nodeMeasure.name),
                    row.get(deptNameExpr),
                    row.get(nodeMeasure.measureOwnerId),
                    null,
                    row.get(nodeMeasure.measureLevelCode),
                    row.get(ilApprovedDateExpr),
                    Boolean.TRUE.equals(row.get(submittedExists)),
                    row.get(submissionDateExpr),
                    row.get(submissionRegDtmExpr),
                    row.get(commentExpr),
                    row.get(taskLastUpdateExpr),
                    row.get(potentialLastUpdateExpr),
                    Boolean.TRUE.equals(row.get(approvalInProgressExistsExpr)),
                    row.get(nodeMeasure.isSecure)));
        }
        return rows;
    }

    private BooleanExpression baseScope(Long businessId) {
        return nodeMeasure.nodeBusinessId.eq(businessId)
                .and(nodeMeasure.isActive.isTrue())
                .and(nodeMeasure.measureStatusCode.eq(ComMeasureStatusCode.START.getCode()))
                .and(nodeMeasure.measureLevelCode.in(TARGET_MEASURE_LEVEL_CODES))
                .and(nodeInitiative.isTmp.isFalse());
    }

    private JPAQuery<?> baseMeasureQuery() {
        return queryFactory
                .from(nodeMeasure)
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId.coalesce(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
    }

    private Expression<LocalDateTime> ilApprovedDateExpr() {
        QMeasureApproval measureApproval = new QMeasureApproval("maIlApproved");
        BooleanExpression previousLevelCondition =
                nodeMeasure.measureLevelCode.eq("02").and(measureApproval.measureLevelCode.eq("01"))
                        .or(nodeMeasure.measureLevelCode.eq("03").and(measureApproval.measureLevelCode.eq("02")))
                        .or(nodeMeasure.measureLevelCode.eq("04").and(measureApproval.measureLevelCode.eq("03")));
        return JPAExpressions.select(measureApproval.approvedDate.max())
                .from(measureApproval)
                .where(
                        measureApproval.nodeMeasureId.eq(nodeMeasure.id),
                        measureApproval.approvalTypeCode.eq(ComApprovalTypeCode.LEVEL_UP.getCode()),
                        measureApproval.approvalStatusCode.eq(ComApprovalStatusCode.APPROVED.getCode()),
                        previousLevelCondition);
    }

    private Expression<LocalDateTime> taskLastUpdateExpr() {
        QMeasureTask measureTask = new QMeasureTask("mtLastUpdate");
        QMeasureTaskHistory measureTaskHistory = new QMeasureTaskHistory("mthLastUpdate");
        return JPAExpressions.select(measureTaskHistory.regDtm.max())
                .from(measureTaskHistory)
                .join(measureTask).on(measureTask.id.eq(measureTaskHistory.measureTaskId))
                .where(measureTask.nodeMeasureId.eq(nodeMeasure.id));
    }

    private Expression<LocalDateTime> potentialLastUpdateExpr() {
        QMeasurePotential measurePotential = new QMeasurePotential("mpLastUpdate");
        QMeasurePotentialHistory measurePotentialHistory = new QMeasurePotentialHistory("mphLastUpdate");
        return JPAExpressions.select(measurePotentialHistory.regDtm.max())
                .from(measurePotentialHistory)
                .join(measurePotential).on(measurePotential.id.eq(measurePotentialHistory.measurePotentialId))
                .where(measurePotential.nodeMeasureId.eq(nodeMeasure.id));
    }

    private Expression<LocalDateTime> lastSubmissionSubmittedDateExpr() {
        QMeasureSubmission msLastSubmission = new QMeasureSubmission("msLastSubmission");
        return JPAExpressions.select(msLastSubmission.submittedDate.max())
                .from(msLastSubmission)
                .where(msLastSubmission.nodeMeasureId.eq(nodeMeasure.id));
    }

    private Expression<LocalDateTime> lastUpdateDateExpr(
            Expression<LocalDateTime> taskLastUpdateExpr,
            Expression<LocalDateTime> potentialLastUpdateExpr) {
        return Expressions.dateTimeTemplate(
                LocalDateTime.class,
                "case when {0} is null then {1} when {1} is null then {0} when {0} >= {1} then {0} else {1} end",
                taskLastUpdateExpr,
                potentialLastUpdateExpr);
    }

    private BooleanExpression approvalInProgressExists() {
        QMeasureApproval measureApproval = new QMeasureApproval("maInProgress");
        return JPAExpressions.selectOne()
                .from(measureApproval)
                .where(
                        measureApproval.nodeMeasureId.eq(nodeMeasure.id),
                        measureApproval.approvalStatusCode.eq(ComApprovalStatusCode.REQUEST.getCode()))
                .exists();
    }

    private NumberExpression<Integer> submissionStatusRankExpr(BooleanExpression submittedExists) {
        return new CaseBuilder()
                .when(submittedExists).then(SubmissionStatus.SUBMITTED.getRank())
                .otherwise(SubmissionStatus.NOT_SUBMITTED.getRank());
    }

    private BooleanExpression submissionStatusCondition(
            SubmissionStatus status,
            BooleanExpression submittedExists) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case SUBMITTED -> submittedExists;
            case NOT_SUBMITTED -> submittedExists.not();
        };
    }

    private BooleanExpression keywordCondition(
            String keyword,
            List<Long> keywordOwnerIds,
            StringExpression deptNameExpr) {
        if (!StringUtils.hasText(keyword) || keyword.trim().isBlank()) {
            return null;
        }
        String likeKeyword = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
        BooleanExpression condition = nodeMeasure.name.lower().like(likeKeyword)
                .or(deptNameExpr.lower().like(likeKeyword));
        BooleanExpression ownerCondition = ownerKeywordCondition(keywordOwnerIds);
        return ownerCondition == null ? condition : condition.or(ownerCondition);
    }

    private BooleanExpression ownerKeywordCondition(List<Long> keywordOwnerIds) {
        if (keywordOwnerIds == null || keywordOwnerIds.isEmpty()) {
            return null;
        }
        return nodeMeasure.measureOwnerId.in(keywordOwnerIds);
    }

    private <T> BooleanExpression optionalEq(com.querydsl.core.types.dsl.SimpleExpression<T> path, T value) {
        return value == null ? null : path.eq(value);
    }

    private OrderSpecifier<?>[] toOrderSpecifiers(
            Sort sort,
            NumberExpression<Integer> submissionStatusRankExpr,
            NumberExpression<Integer> approvalProgressRankExpr,
            Expression<LocalDateTime> ilApprovedDateExpr,
            Expression<LocalDateTime> submissionDateExpr,
            Expression<LocalDateTime> lastUpdateDateExpr,
            StringExpression deptNameExpr) {
        List<OrderSpecifier<?>> orders = new ArrayList<>();
        for (Sort.Order order : sort) {
            Order direction = order.isAscending() ? Order.ASC : Order.DESC;
            String property = order.getProperty();
            switch (property) {
                case "trackingId" -> orders.add(new OrderSpecifier<>(direction, nodeMeasure.trackingId));
                case "moduleName" -> orders.add(new OrderSpecifier<>(direction, nodeModule.name));
                case "workstreamName" -> orders.add(new OrderSpecifier<>(direction, nodeWorkstream.name));
                case "measureName" -> orders.add(new OrderSpecifier<>(direction, nodeMeasure.name));
                case "departmentName" -> orders.add(new OrderSpecifier<>(direction, deptNameExpr));
                case "currentIl" -> orders.add(new OrderSpecifier<>(direction, nodeMeasure.measureLevelCode));
                case "ilApprovedDate" -> orders.add(new OrderSpecifier<>(direction, ilApprovedDateExpr));
                case "submissionStatus" -> orders.add(new OrderSpecifier<>(direction, submissionStatusRankExpr));
                case "submissionDate" -> orders.add(new OrderSpecifier<>(direction, submissionDateExpr));
                case "lastUpdateDate" -> orders.add(new OrderSpecifier<>(direction, lastUpdateDateExpr));
                case "isApprovalInProgress" -> orders.add(new OrderSpecifier<>(direction, approvalProgressRankExpr));
                default -> {
                }
            }
        }
        orders.add(nodeMeasure.id.asc());
        return orders.toArray(OrderSpecifier[]::new);
    }
}
