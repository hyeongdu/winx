package com.lge.winx.biz.measure.dashboard.persistence.query;

import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.freezing.persistence.entity.QDeadlineSetting;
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
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.core.types.dsl.Expressions;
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
    public DeadlineSettingRow findEffectiveDeadline(Long businessId, int year, int month) {
        QDeadlineSetting deadlineSetting = QDeadlineSetting.deadlineSetting;
        // 1) 해당 연/월에 맞는 활성 마감일정이 있으면 우선 사용
        Tuple monthlyRow = queryFactory
                .select(deadlineSetting.day, deadlineSetting.time)
                .from(deadlineSetting)
                .where(
                        deadlineSetting.nodeBusinessId.eq(businessId),
                        deadlineSetting.isActive.isTrue(),
                        deadlineSetting.year.eq(year),
                        deadlineSetting.month.eq(month))
                .orderBy(deadlineSetting.regDtm.desc(), deadlineSetting.id.desc())
                .fetchFirst();
        if (monthlyRow != null) {
            return new DeadlineSettingRow(monthlyRow.get(deadlineSetting.day), monthlyRow.get(deadlineSetting.time));
        }

        // 2) 연/월 지정 설정이 없으면 매월 반복(isMonthlyRepeat=true) 설정을 fallback으로 사용
        Tuple repeatRow = queryFactory
                .select(deadlineSetting.day, deadlineSetting.time)
                .from(deadlineSetting)
                .where(
                        deadlineSetting.nodeBusinessId.eq(businessId),
                        deadlineSetting.isActive.isTrue(),
                        deadlineSetting.isMonthlyRepeat.isTrue())
                .orderBy(deadlineSetting.regDtm.desc(), deadlineSetting.id.desc())
                .fetchFirst();
        if (repeatRow == null) {
            return null;
        }
        return new DeadlineSettingRow(repeatRow.get(deadlineSetting.day), repeatRow.get(deadlineSetting.time));
    }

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
    public SubmissionPageResult findSubmissionPage(
            SubmissionSearchQuery query,
            int year,
            int month,
            boolean hasDeadline,
            boolean deadlinePassed,
            Pageable pageable) {
        // 부서명 조회용 공통코드 alias
        com.lge.winx.common.persistence.entity.QComCode departmentCode =
                new com.lge.winx.common.persistence.entity.QComCode("departmentCode");
        QMeasureSubmission msCurrent = new QMeasureSubmission("msCurrent");

        // 재사용 표현식(서브쿼리/CASE)
        BooleanExpression submittedExists = msCurrent.id.isNotNull();
        Expression<LocalDateTime> submissionDateExpr = msCurrent.submittedDate;
        Expression<LocalDateTime> submissionRegDtmExpr = msCurrent.regDtm;
        Expression<String> commentExpr = msCurrent.comment;
        Expression<LocalDateTime> ilApprovedDateExpr = ilApprovedDateExpr();
        Expression<LocalDateTime> taskLastUpdateExpr = taskLastUpdateExpr();
        Expression<LocalDateTime> potentialLastUpdateExpr = potentialLastUpdateExpr();
        Expression<LocalDateTime> lastUpdateDateExpr = lastUpdateDateExpr(taskLastUpdateExpr, potentialLastUpdateExpr);
        BooleanExpression approvalInProgressExistsExpr = approvalInProgressExists();
        NumberExpression<Integer> submissionStatusRankExpr =
                submissionStatusRankExpr(submittedExists, hasDeadline, deadlinePassed);
        NumberExpression<Integer> approvalProgressRankExpr = new CaseBuilder()
                .when(approvalInProgressExistsExpr).then(0)
                .otherwise(1);

        // 기본 스코프 + 선택 필터 + keyword + submissionStatus 필터 조합
        BooleanExpression where = baseScope(query.getBusinessId())
                .and(optionalEq(nodeModule.id, query.getModuleId()))
                .and(optionalEq(nodeWorkstream.id, query.getWorkstreamId()))
                .and(optionalEq(nodeProject.id, query.getProjectId()))
                .and(optionalEq(nodeInitiative.id, query.getInitiativeId()))
                .and(optionalEq(nodeMeasure.id, query.getMeasureId()))
                .and(keywordCondition(query.getKeyword(), departmentCode))
                .and(submissionStatusCondition(query.getSubmissionStatus(), submittedExists, hasDeadline, deadlinePassed));

        // 실제 목록 조회 쿼리
        JPAQuery<Tuple> contentQuery = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(user).on(user.ifUserId.eq(nodeMeasure.measureOwnerId))
                .leftJoin(departmentCode).on(
                        departmentCode.groupCode.eq(ComCodeGroup.DEPARTMENT_CODE.getGroupCode()),
                        departmentCode.code.eq(user.departmentCode))
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeWorkstream.name,
                        nodeMeasure.name,
                        departmentCode.name,
                        user.userName,
                        nodeMeasure.measureLevelCode,
                        ilApprovedDateExpr,
                        submittedExists,
                        submissionDateExpr,
                        submissionRegDtmExpr,
                        commentExpr,
                        taskLastUpdateExpr,
                        potentialLastUpdateExpr,
                        approvalInProgressExistsExpr)
                .where(where)
                .orderBy(toOrderSpecifiers(pageable.getSort(), submissionStatusRankExpr, approvalProgressRankExpr,
                        ilApprovedDateExpr, submissionDateExpr, lastUpdateDateExpr, departmentCode))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize());

        List<Tuple> contentRows = contentQuery.fetch();

        // total count 조회(목록 쿼리와 동일 where 조건)
        Long total = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(user).on(user.ifUserId.eq(nodeMeasure.measureOwnerId))
                .leftJoin(departmentCode).on(
                        departmentCode.groupCode.eq(ComCodeGroup.DEPARTMENT_CODE.getGroupCode()),
                        departmentCode.code.eq(user.departmentCode))
                .select(nodeMeasure.id.countDistinct())
                .where(where)
                .fetchOne();

        // Tuple -> SubmissionRow DTO 매핑
        List<SubmissionRow> rows = new ArrayList<>();
        for (Tuple row : contentRows) {
            rows.add(new SubmissionRow(
                    row.get(nodeMeasure.id),
                    row.get(nodeMeasure.trackingId),
                    row.get(nodeModule.name),
                    row.get(nodeWorkstream.name),
                    row.get(nodeMeasure.name),
                    row.get(departmentCode.name),
                    row.get(user.userName),
                    row.get(nodeMeasure.measureLevelCode),
                    row.get(ilApprovedDateExpr),
                    Boolean.TRUE.equals(row.get(submittedExists)),
                    row.get(submissionDateExpr),
                    row.get(submissionRegDtmExpr),
                    row.get(commentExpr),
                    row.get(taskLastUpdateExpr),
                    row.get(potentialLastUpdateExpr),
                    Boolean.TRUE.equals(row.get(approvalInProgressExistsExpr))));
        }

        return new SubmissionPageResult(total == null ? 0L : total, rows);
    }

    @Override
    public List<SubmissionRow> findSubmissionList(
            SubmissionSearchQuery query,
            int year,
            int month,
            boolean hasDeadline,
            boolean deadlinePassed,
            Sort sort) {
        com.lge.winx.common.persistence.entity.QComCode departmentCode =
                new com.lge.winx.common.persistence.entity.QComCode("departmentCode");
        QMeasureSubmission msCurrent = new QMeasureSubmission("msCurrent");

        BooleanExpression submittedExists = msCurrent.id.isNotNull();
        Expression<LocalDateTime> submissionDateExpr = msCurrent.submittedDate;
        Expression<LocalDateTime> submissionRegDtmExpr = msCurrent.regDtm;
        Expression<String> commentExpr = msCurrent.comment;
        Expression<LocalDateTime> ilApprovedDateExpr = ilApprovedDateExpr();
        Expression<LocalDateTime> taskLastUpdateExpr = taskLastUpdateExpr();
        Expression<LocalDateTime> potentialLastUpdateExpr = potentialLastUpdateExpr();
        Expression<LocalDateTime> lastUpdateDateExpr = lastUpdateDateExpr(taskLastUpdateExpr, potentialLastUpdateExpr);
        BooleanExpression approvalInProgressExistsExpr = approvalInProgressExists();
        NumberExpression<Integer> submissionStatusRankExpr =
                submissionStatusRankExpr(submittedExists, hasDeadline, deadlinePassed);
        NumberExpression<Integer> approvalProgressRankExpr = new CaseBuilder()
                .when(approvalInProgressExistsExpr).then(0)
                .otherwise(1);

        BooleanExpression where = baseScope(query.getBusinessId())
                .and(optionalEq(nodeModule.id, query.getModuleId()))
                .and(optionalEq(nodeWorkstream.id, query.getWorkstreamId()))
                .and(optionalEq(nodeProject.id, query.getProjectId()))
                .and(optionalEq(nodeInitiative.id, query.getInitiativeId()))
                .and(optionalEq(nodeMeasure.id, query.getMeasureId()))
                .and(keywordCondition(query.getKeyword(), departmentCode))
                .and(submissionStatusCondition(query.getSubmissionStatus(), submittedExists, hasDeadline, deadlinePassed));

        List<Tuple> contentRows = baseMeasureQuery()
                .leftJoin(msCurrent).on(
                        msCurrent.nodeMeasureId.eq(nodeMeasure.id),
                        msCurrent.year.eq(year),
                        msCurrent.month.eq(month))
                .leftJoin(user).on(user.ifUserId.eq(nodeMeasure.measureOwnerId))
                .leftJoin(departmentCode).on(
                        departmentCode.groupCode.eq(ComCodeGroup.DEPARTMENT_CODE.getGroupCode()),
                        departmentCode.code.eq(user.departmentCode))
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeWorkstream.name,
                        nodeMeasure.name,
                        departmentCode.name,
                        user.userName,
                        nodeMeasure.measureLevelCode,
                        ilApprovedDateExpr,
                        submittedExists,
                        submissionDateExpr,
                        submissionRegDtmExpr,
                        commentExpr,
                        taskLastUpdateExpr,
                        potentialLastUpdateExpr,
                        approvalInProgressExistsExpr)
                .where(where)
                .orderBy(toOrderSpecifiers(sort, submissionStatusRankExpr, approvalProgressRankExpr,
                        ilApprovedDateExpr, submissionDateExpr, lastUpdateDateExpr, departmentCode))
                .fetch();

        List<SubmissionRow> rows = new ArrayList<>();
        for (Tuple row : contentRows) {
            rows.add(new SubmissionRow(
                    row.get(nodeMeasure.id),
                    row.get(nodeMeasure.trackingId),
                    row.get(nodeModule.name),
                    row.get(nodeWorkstream.name),
                    row.get(nodeMeasure.name),
                    row.get(departmentCode.name),
                    row.get(user.userName),
                    row.get(nodeMeasure.measureLevelCode),
                    row.get(ilApprovedDateExpr),
                    Boolean.TRUE.equals(row.get(submittedExists)),
                    row.get(submissionDateExpr),
                    row.get(submissionRegDtmExpr),
                    row.get(commentExpr),
                    row.get(taskLastUpdateExpr),
                    row.get(potentialLastUpdateExpr),
                    Boolean.TRUE.equals(row.get(approvalInProgressExistsExpr))));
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

    private NumberExpression<Integer> submissionStatusRankExpr(
            BooleanExpression submittedExists,
            boolean hasDeadline,
            boolean deadlinePassed) {
        if (hasDeadline && deadlinePassed) {
            return new CaseBuilder()
                    .when(submittedExists).then(SubmissionStatus.SUBMITTED.getRank())
                    .otherwise(SubmissionStatus.NOT_SUBMITTED.getRank());
        }
        return new CaseBuilder()
                .when(submittedExists).then(SubmissionStatus.SUBMITTED.getRank())
                .otherwise(SubmissionStatus.PENDING.getRank());
    }

    private BooleanExpression submissionStatusCondition(
            SubmissionStatus status,
            BooleanExpression submittedExists,
            boolean hasDeadline,
            boolean deadlinePassed) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case SUBMITTED -> submittedExists;
            case PENDING -> (hasDeadline && deadlinePassed)
                    ? alwaysFalse()
                    : submittedExists.not();
            case NOT_SUBMITTED -> (hasDeadline && deadlinePassed)
                    ? submittedExists.not()
                    : alwaysFalse();
        };
    }

    private BooleanExpression alwaysFalse() {
        return Expressions.FALSE.isTrue();
    }

    private BooleanExpression keywordCondition(
            String keyword,
            com.lge.winx.common.persistence.entity.QComCode departmentCode) {
        if (!StringUtils.hasText(keyword) || keyword.trim().isBlank()) {
            return null;
        }
        String likeKeyword = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
        return nodeMeasure.name.lower().like(likeKeyword)
                .or(user.userName.lower().like(likeKeyword))
                .or(departmentCode.name.lower().like(likeKeyword));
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
            com.lge.winx.common.persistence.entity.QComCode departmentCode) {
        List<OrderSpecifier<?>> orders = new ArrayList<>();
        for (Sort.Order order : sort) {
            Order direction = order.isAscending() ? Order.ASC : Order.DESC;
            String property = order.getProperty();
            switch (property) {
                case "trackingId" -> orders.add(new OrderSpecifier<>(direction, nodeMeasure.trackingId));
                case "moduleName" -> orders.add(new OrderSpecifier<>(direction, nodeModule.name));
                case "workstreamName" -> orders.add(new OrderSpecifier<>(direction, nodeWorkstream.name));
                case "measureName" -> orders.add(new OrderSpecifier<>(direction, nodeMeasure.name));
                case "departmentName" -> orders.add(new OrderSpecifier<>(direction, departmentCode.name));
                case "measureOwnerName" -> orders.add(new OrderSpecifier<>(direction, user.userName));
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
