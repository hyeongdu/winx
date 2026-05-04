package com.lge.winx.biz.measure.report.persistence.query;

import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.lookup.persistence.entity.QMeasureAccount.measureAccount;
import static com.lge.winx.biz.lookup.persistence.entity.QMeasureCustomized.measureCustomized;
import static com.lge.winx.biz.lookup.persistence.entity.QMeasureFrequency.measureFrequency;
import static com.lge.winx.biz.lookup.persistence.entity.QMeasureType.measureType;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential.measurePotential;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail.measurePotentialDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlan.measurePotentialPlan;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission.measureSubmission;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureTask.measureTask;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;
import static com.lge.winx.common.persistence.entity.QComCode.comCode;
import static com.lge.winx.common.persistence.entity.QDepartment.department;
import static com.lge.winx.common.persistence.entity.QLegalEntity.legalEntity;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.persistence.entity.QUser;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureAccount;
import com.lge.winx.biz.measure.report.api.dto.ReportFilters;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewRequest;
import com.lge.winx.biz.measure.report.persistence.port.ReportPreviewQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSubmission;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.persistence.entity.QComCode;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasureSecurityUser;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReportPreviewQueryAdapter implements ReportPreviewQueryPort {

    private final JPAQueryFactory queryFactory;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public ReportPreviewRawData findPreviewData(ReportPreviewRequest request, Long viewerMemberId) {
        List<MeasureBaseRow> measures = fetchMeasures(request, viewerMemberId);
        if (measures.isEmpty()) {
            return new ReportPreviewRawData(Collections.emptyList(), Collections.emptyList(),
                    Collections.emptyList(), Collections.emptyList());
        }

        List<Long> measureIds = measures.stream()
                .map(MeasureBaseRow::nodeMeasureId)
                .toList();

        return new ReportPreviewRawData(
                measures,
                fetchTasks(measureIds),
                fetchPlanAmounts(measureIds, request.getFilters()),
                fetchActFcAmounts(measureIds, request.getFilters()));
    }

    /**
     * {@link com.lge.winx.biz.measure.nodemeasure.application.MeasureSecurityAccessEvaluator} 와 동일한 열람 규칙을
     * measure 목록 단계 WHERE에 반영한다. (해당 measure는 task·potential 조회 대상에서도 제외됨)
     */
    private List<MeasureBaseRow> fetchMeasures(ReportPreviewRequest request, Long viewerMemberId) {
        QUser owner = new QUser("reportOwner");
        QUser leader = new QUser("reportLeader");
        QUser controller = new QUser("reportController");
        QMeasureApproval measureApproval = new QMeasureApproval("reportApprovedDate");
        QMeasureSubmission latestSubmission = new QMeasureSubmission("reportLatestSubmission");
        Expression<java.time.LocalDateTime> approvedDateExpr = JPAExpressions.select(measureApproval.approvedDate.max())
                .from(measureApproval)
                .where(
                        measureApproval.nodeMeasureId.eq(nodeMeasure.id),
                        measureApproval.approvalTypeCode.eq(ComApprovalTypeCode.LEVEL_UP.getCode()),
                        measureApproval.approvalStatusCode.eq(ComApprovalStatusCode.APPROVED.getCode()),
                        previousLevelCondition(measureApproval));
        Expression<java.time.LocalDateTime> submissionDateExpr = JPAExpressions.select(latestSubmission.submittedDate.max())
                .from(latestSubmission)
                .where(latestSubmission.nodeMeasureId.eq(nodeMeasure.id));

        StringExpression legalEntityNameExpr = preferredName(legalEntity.nameEn, legalEntity.name);
        StringExpression departmentNameExpr = preferredName(department.nameEn, department.name);
        StringExpression measureTypeNameExpr = preferredName(measureType.nameEn, measureType.name);
        StringExpression frequencyNameExpr = preferredName(measureFrequency.nameEn, measureFrequency.name);
        StringExpression ohAccountNameExpr = preferredName(measureAccount.nameEn, measureAccount.name);
        StringExpression statusNameExpr = preferredName(comCode.nameEn, comCode.name);

        List<Tuple> rows = queryFactory
                .select(
                        nodeMeasure.id,
                        nodeMeasure.trackingId,
                        nodeModule.name,
                        nodeWorkstream.name,
                        nodeProject.name,
                        nodeInitiative.name,
                        nodeMeasure.name,
                        legalEntityNameExpr,
                        departmentNameExpr,
                        owner.name,
                        nodeMeasure.startYear,
                        nodeMeasure.endYear,
                        measureTypeNameExpr,
                        frequencyNameExpr,
                        measureCustomized.name,
                        nodeMeasure.measureLevelCode,
                        statusNameExpr,
                        nodeMeasure.regDtm,
                        approvedDateExpr,
                        nodeMeasure.updDtm,
                        submissionDateExpr,
                        nodeMeasure.description,
                        nodeMeasure.assumptionOfMeasure,
                        leader.name,
                        controller.name,
                        ohAccountNameExpr,
                        nodeMeasure.currencyCode,
                        nodeMeasure.measureStatusCode)
                .from(nodeMeasure)
                .innerJoin(nodeInitiative).on(
                        nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId),
                        nodeInitiative.isActive.isTrue())
                .leftJoin(nodeProject).on(
                        nodeProject.id.eq(nodeInitiative.nodeProjectId),
                        nodeProject.isActive.isTrue())
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId.coalesce(nodeProject.nodeWorkstreamId)),
                        nodeWorkstream.isActive.isTrue())
                .leftJoin(nodeModule).on(
                        nodeModule.id.eq(nodeWorkstream.nodeModuleId),
                        nodeModule.isActive.isTrue())
                .leftJoin(legalEntity).on(
                        legalEntity.code.eq(nodeMeasure.measureLegalEntityCode),
                        legalEntity.isActive.isTrue())
                .leftJoin(department).on(
                        department.code.eq(nodeMeasure.departmentCode),
                        department.isActive.isTrue())
                .leftJoin(owner).on(
                        owner.id.eq(nodeMeasure.measureOwnerId),
                        owner.isActive.isTrue())
                .leftJoin(leader).on(
                        leader.id.eq(nodeMeasure.moduleLeaderId),
                        leader.isActive.isTrue())
                .leftJoin(controller).on(
                        controller.id.eq(nodeMeasure.moduleControllerId),
                        controller.isActive.isTrue())
                .leftJoin(measureType).on(
                        measureType.code.eq(nodeMeasure.measureTypeCode),
                        measureType.isActive.isTrue())
                .leftJoin(measureFrequency).on(
                        measureFrequency.code.eq(nodeMeasure.measureFrequencyCode),
                        measureFrequency.isActive.isTrue())
                .leftJoin(measureCustomized).on(
                        measureCustomized.code.eq(nodeMeasure.measureCustomizedCode),
                        measureCustomized.isActive.isTrue())
                .leftJoin(measureAccount).on(
                        measureAccount.code.eq(nodeMeasure.measureAccountCode),
                        measureAccount.isActive.isTrue())
                .leftJoin(comCode).on(
                        comCode.groupCode.eq(ComCodeGroup.MEASURE_STATUS_CODE.getGroupCode()),
                        comCode.code.eq(nodeMeasure.measureStatusCode),
                        comCode.isActive.isTrue())
                .where(measureFetchWhere(request, viewerMemberId))
                .orderBy(nodeMeasure.trackingId.asc(), nodeMeasure.id.asc())
                .fetch();

        List<MeasureBaseRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            String statusName = firstNonBlank(
                    row.get(statusNameExpr),
                    resolveMeasureStatusName(row.get(nodeMeasure.measureStatusCode)),
                    row.get(nodeMeasure.measureStatusCode));
            result.add(new MeasureBaseRow(
                    row.get(nodeMeasure.id),
                    row.get(nodeMeasure.trackingId),
                    row.get(nodeModule.name),
                    row.get(nodeWorkstream.name),
                    row.get(nodeProject.name),
                    row.get(nodeInitiative.name),
                    row.get(nodeMeasure.name),
                    row.get(legalEntityNameExpr),
                    row.get(departmentNameExpr),
                    row.get(owner.name),
                    row.get(nodeMeasure.startYear),
                    row.get(nodeMeasure.endYear),
                    row.get(measureTypeNameExpr),
                    row.get(frequencyNameExpr),
                    row.get(measureCustomized.name),
                    resolveMeasureLevelName(row.get(nodeMeasure.measureLevelCode)),
                    statusName,
                    row.get(nodeMeasure.regDtm),
                    row.get(approvedDateExpr),
                    row.get(nodeMeasure.updDtm),
                    row.get(submissionDateExpr),
                    row.get(nodeMeasure.description),
                    row.get(nodeMeasure.assumptionOfMeasure),
                    row.get(leader.name),
                    row.get(controller.name),
                    row.get(ohAccountNameExpr),
                    row.get(nodeMeasure.currencyCode)));
        }
        return result;
    }

    private List<TaskRow> fetchTasks(List<Long> measureIds) {
        if (measureIds.isEmpty()) {
            return Collections.emptyList();
        }

        QComCode taskStatus = new QComCode("reportTaskStatus");
        StringExpression taskStatusNameExpr = preferredName(taskStatus.nameEn, taskStatus.name);
        List<Tuple> rows = queryFactory
                .select(
                        measureTask.nodeMeasureId,
                        measureTask.trackingId,
                        measureTask.action,
                        measureTask.remarks,
                        taskStatusNameExpr,
                        measureTask.planStartDate,
                        measureTask.planEndDate,
                        measureTask.startDate,
                        measureTask.endDate,
                        measureTask.taskStatusCode)
                .from(measureTask)
                .leftJoin(taskStatus).on(
                        taskStatus.groupCode.eq(ComCodeGroup.TASK_STATUS_CODE.getGroupCode()),
                        taskStatus.code.eq(measureTask.taskStatusCode),
                        taskStatus.isActive.isTrue())
                .where(
                        measureTask.nodeMeasureId.in(measureIds),
                        measureTask.isActive.isTrue())
                .orderBy(measureTask.nodeMeasureId.asc(), measureTask.trackingId.asc(), measureTask.id.asc())
                .fetch();

        List<TaskRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            result.add(new TaskRow(
                    row.get(measureTask.nodeMeasureId),
                    row.get(measureTask.trackingId),
                    row.get(measureTask.action),
                    row.get(measureTask.remarks),
                    firstNonBlank(row.get(taskStatusNameExpr), row.get(measureTask.taskStatusCode)),
                    row.get(measureTask.planStartDate),
                    row.get(measureTask.planEndDate),
                    row.get(measureTask.startDate),
                    row.get(measureTask.endDate)));
        }
        return result;
    }

    private List<PotentialAmountRow> fetchPlanAmounts(List<Long> measureIds, ReportFilters filters) {
        if (measureIds.isEmpty()) {
            return Collections.emptyList();
        }

        QMeasureAccount medium = new QMeasureAccount("reportPlanAccountMedium");
        QMeasureAccount parent = new QMeasureAccount("reportPlanAccountParent");

        StringExpression accountLargeNameExpr = coalesce(
                preferredName(parent.nameEn, parent.name),
                preferredName(medium.nameEn, medium.name));
        StringExpression accountMediumNameExpr = new CaseBuilder()
                .when(measurePotentialPlan.measureAccountCode.eq("AC0052"))
                .then(coalesce(measurePotentialPlan.measureAccountName, measurePotentialPlan.measureAccountCode))
                .otherwise(coalesce(
                        preferredName(medium.nameEn, medium.name),
                        measurePotentialPlan.measureAccountName,
                        measurePotentialPlan.measureAccountCode));

        List<Tuple> rows = queryFactory
                .select(
                        measurePotentialPlan.nodeMeasureId,
                        measurePotentialPlan.measureAccountCode,
                        parent.code,
                        accountLargeNameExpr,
                        accountMediumNameExpr,
                        nodeMeasure.currencyCode,
                        measurePotentialPlanDetail.year,
                        measurePotentialPlanDetail.amountJan,
                        measurePotentialPlanDetail.amountFeb,
                        measurePotentialPlanDetail.amountMar,
                        measurePotentialPlanDetail.amountApr,
                        measurePotentialPlanDetail.amountMay,
                        measurePotentialPlanDetail.amountJun,
                        measurePotentialPlanDetail.amountJul,
                        measurePotentialPlanDetail.amountAug,
                        measurePotentialPlanDetail.amountSep,
                        measurePotentialPlanDetail.amountOct,
                        measurePotentialPlanDetail.amountNov,
                        measurePotentialPlanDetail.amountDec,
                        measurePotentialPlanDetail.updDtm)
                .from(measurePotentialPlan)
                .join(nodeMeasure).on(nodeMeasure.id.eq(measurePotentialPlan.nodeMeasureId))
                .join(measurePotentialPlanDetail).on(measurePotentialPlanDetail.measurePotentialPlanId.eq(measurePotentialPlan.id))
                .leftJoin(medium).on(
                        medium.code.eq(measurePotentialPlan.measureAccountCode),
                        medium.isActive.isTrue())
                .leftJoin(parent).on(
                        parent.code.eq(medium.parentCode),
                        parent.isActive.isTrue())
                .where(
                        measurePotentialPlan.nodeMeasureId.in(measureIds),
                        measurePotentialPlan.isActive.isTrue(),
                        yearPredicate(measurePotentialPlanDetail.year, filters))
                .orderBy(
                        measurePotentialPlan.nodeMeasureId.asc(),
                        parent.sortOrder.asc().nullsLast(),
                        medium.sortOrder.asc().nullsLast(),
                        measurePotentialPlan.measureAccountName.asc().nullsLast(),
                        measurePotentialPlanDetail.year.asc())
                .fetch();

        return mapPotentialRows(rows,
                measurePotentialPlan.nodeMeasureId,
                measurePotentialPlan.measureAccountCode,
                parent.code,
                accountLargeNameExpr,
                accountMediumNameExpr,
                nodeMeasure.currencyCode,
                measurePotentialPlanDetail.year,
                measurePotentialPlanDetail.amountJan,
                measurePotentialPlanDetail.amountFeb,
                measurePotentialPlanDetail.amountMar,
                measurePotentialPlanDetail.amountApr,
                measurePotentialPlanDetail.amountMay,
                measurePotentialPlanDetail.amountJun,
                measurePotentialPlanDetail.amountJul,
                measurePotentialPlanDetail.amountAug,
                measurePotentialPlanDetail.amountSep,
                measurePotentialPlanDetail.amountOct,
                measurePotentialPlanDetail.amountNov,
                measurePotentialPlanDetail.amountDec,
                measurePotentialPlanDetail.updDtm);
    }

    private List<PotentialAmountRow> fetchActFcAmounts(List<Long> measureIds, ReportFilters filters) {
        if (measureIds.isEmpty()) {
            return Collections.emptyList();
        }

        QMeasureAccount medium = new QMeasureAccount("reportActAccountMedium");
        QMeasureAccount parent = new QMeasureAccount("reportActAccountParent");

        StringExpression accountLargeNameExpr = coalesce(
                preferredName(parent.nameEn, parent.name),
                preferredName(medium.nameEn, medium.name));
        StringExpression accountMediumNameExpr = new CaseBuilder()
                .when(measurePotential.measureAccountCode.eq("AC0052"))
                .then(coalesce(measurePotential.measureAccountName, measurePotential.measureAccountCode))
                .otherwise(coalesce(
                        preferredName(medium.nameEn, medium.name),
                        measurePotential.measureAccountName,
                        measurePotential.measureAccountCode));

        List<Tuple> rows = queryFactory
                .select(
                        measurePotential.nodeMeasureId,
                        measurePotential.measureAccountCode,
                        parent.code,
                        accountLargeNameExpr,
                        accountMediumNameExpr,
                        nodeMeasure.currencyCode,
                        measurePotentialDetail.year,
                        measurePotentialDetail.amountJan,
                        measurePotentialDetail.amountFeb,
                        measurePotentialDetail.amountMar,
                        measurePotentialDetail.amountApr,
                        measurePotentialDetail.amountMay,
                        measurePotentialDetail.amountJun,
                        measurePotentialDetail.amountJul,
                        measurePotentialDetail.amountAug,
                        measurePotentialDetail.amountSep,
                        measurePotentialDetail.amountOct,
                        measurePotentialDetail.amountNov,
                        measurePotentialDetail.amountDec,
                        measurePotentialDetail.updDtm)
                .from(measurePotential)
                .join(nodeMeasure).on(nodeMeasure.id.eq(measurePotential.nodeMeasureId))
                .join(measurePotentialDetail).on(measurePotentialDetail.measurePotentialId.eq(measurePotential.id))
                .leftJoin(medium).on(
                        medium.code.eq(measurePotential.measureAccountCode),
                        medium.isActive.isTrue())
                .leftJoin(parent).on(
                        parent.code.eq(medium.parentCode),
                        parent.isActive.isTrue())
                .where(
                        measurePotential.nodeMeasureId.in(measureIds),
                        measurePotential.isActive.isTrue(),
                        yearPredicate(measurePotentialDetail.year, filters))
                .orderBy(
                        measurePotential.nodeMeasureId.asc(),
                        parent.sortOrder.asc().nullsLast(),
                        medium.sortOrder.asc().nullsLast(),
                        measurePotential.measureAccountName.asc().nullsLast(),
                        measurePotentialDetail.year.asc())
                .fetch();

        return mapPotentialRows(rows,
                measurePotential.nodeMeasureId,
                measurePotential.measureAccountCode,
                parent.code,
                accountLargeNameExpr,
                accountMediumNameExpr,
                nodeMeasure.currencyCode,
                measurePotentialDetail.year,
                measurePotentialDetail.amountJan,
                measurePotentialDetail.amountFeb,
                measurePotentialDetail.amountMar,
                measurePotentialDetail.amountApr,
                measurePotentialDetail.amountMay,
                measurePotentialDetail.amountJun,
                measurePotentialDetail.amountJul,
                measurePotentialDetail.amountAug,
                measurePotentialDetail.amountSep,
                measurePotentialDetail.amountOct,
                        measurePotentialDetail.amountNov,
                measurePotentialDetail.amountDec,
                measurePotentialDetail.updDtm);
    }

    private List<PotentialAmountRow> mapPotentialRows(
            List<Tuple> rows,
            Expression<Long> measureIdExpr,
            Expression<String> accountCodeExpr,
            Expression<String> accountLargeCodeExpr,
            Expression<String> accountLargeNameExpr,
            Expression<String> accountMediumNameExpr,
            Expression<String> currencyExpr,
            Expression<Integer> yearExpr,
            Expression<BigDecimal> janExpr,
            Expression<BigDecimal> febExpr,
            Expression<BigDecimal> marExpr,
            Expression<BigDecimal> aprExpr,
            Expression<BigDecimal> mayExpr,
            Expression<BigDecimal> junExpr,
            Expression<BigDecimal> julExpr,
            Expression<BigDecimal> augExpr,
            Expression<BigDecimal> sepExpr,
            Expression<BigDecimal> octExpr,
            Expression<BigDecimal> novExpr,
            Expression<BigDecimal> decExpr,
            Expression<java.time.LocalDateTime> updDtmExpr) {
        List<PotentialAmountRow> result = new ArrayList<>();
        for (Tuple row : rows) {
            String accountCode = row.get(accountCodeExpr);
            String accountMediumName = firstNonBlank(row.get(accountMediumNameExpr), accountCode);
            result.add(new PotentialAmountRow(
                    row.get(measureIdExpr),
                    buildAccountKey(accountCode, accountMediumName),
                    row.get(accountLargeCodeExpr),
                    row.get(accountLargeNameExpr),
                    accountMediumName,
                    row.get(currencyExpr),
                    row.get(yearExpr),
                    row.get(janExpr),
                    row.get(febExpr),
                    row.get(marExpr),
                    row.get(aprExpr),
                    row.get(mayExpr),
                    row.get(junExpr),
                    row.get(julExpr),
                    row.get(augExpr),
                    row.get(sepExpr),
                    row.get(octExpr),
                    row.get(novExpr),
                    row.get(decExpr),
                    row.get(updDtmExpr)));
        }
        return result;
    }

    private BooleanExpression measureFetchWhere(ReportPreviewRequest request, Long viewerMemberId) {
        BooleanExpression predicate = baseMeasurePredicate(request);
        BooleanExpression visibility = measureSecurityVisibilityPredicate(request, viewerMemberId);
        return visibility != null ? predicate.and(visibility) : predicate;
    }

    /** null 이면 (사업 PMO/Admin) 추가 제한 없음 */
    private BooleanExpression measureSecurityVisibilityPredicate(ReportPreviewRequest request, Long viewerMemberId) {
        Long businessId = request.getNodeBusinessId();
        if (viewerMemberId != null && userBusinessRoleResolver.isPmoOrAdmin(viewerMemberId, businessId)) {
            return null;
        }

        BooleanExpression notSecure = nodeMeasure.isSecure.isFalse().or(nodeMeasure.isSecure.isNull());
        if (viewerMemberId == null) {
            return notSecure;
        }

        BooleanExpression staffing = nodeMeasure.measureOwnerId.eq(viewerMemberId)
                .or(nodeMeasure.pmoId.eq(viewerMemberId))
                .or(nodeMeasure.moduleLeaderId.eq(viewerMemberId))
                .or(nodeMeasure.moduleControllerId.eq(viewerMemberId))
                .or(nodeMeasure.boardCoachId.eq(viewerMemberId));

        QMeasureSecurityUser readerRow = new QMeasureSecurityUser("reportMeasureSecurityReader");
        BooleanExpression reader = JPAExpressions.selectOne()
                .from(readerRow)
                .where(
                        readerRow.nodeMeasureId.eq(nodeMeasure.id),
                        readerRow.readerId.eq(viewerMemberId))
                .exists();

        return notSecure.or(staffing).or(reader);
    }

    private BooleanExpression baseMeasurePredicate(ReportPreviewRequest request) {
        ReportFilters filters = request.getFilters();
        BooleanExpression predicate = nodeMeasure.nodeBusinessId.eq(request.getNodeBusinessId())
                .and(nodeMeasure.isActive.isTrue());

        if (filters == null) {
            return predicate;
        }
        if (filters.getMeasureYear() != null) {
            predicate = predicate
                    .and(nodeMeasure.startYear.loe(filters.getMeasureYear()))
                    .and(nodeMeasure.endYear.goe(filters.getMeasureYear()));
        }
        if (filters.getModuleIds() != null && !filters.getModuleIds().isEmpty()) {
            predicate = predicate.and(nodeModule.id.in(filters.getModuleIds()));
        }
        if (filters.getLegalEntityCodes() != null && !filters.getLegalEntityCodes().isEmpty()) {
            predicate = predicate.and(nodeMeasure.measureLegalEntityCode.in(filters.getLegalEntityCodes()));
        }
        BooleanExpression statusPredicate = statusPredicate(filters);
        if (statusPredicate != null) {
            predicate = predicate.and(statusPredicate);
        }
        return predicate;
    }

    private BooleanExpression statusPredicate(ReportFilters filters) {
        if (filters == null || filters.getStatusCodes() == null || filters.getStatusCodes().isEmpty()) {
            return null;
        }

        List<String> actualCodes = new ArrayList<>();
        boolean excludeDropped = false;
        for (String statusCode : filters.getStatusCodes()) {
            if (statusCode == null || statusCode.isBlank()) {
                continue;
            }
            String normalized = statusCode.trim();
            if ("ALL".equalsIgnoreCase(normalized)) {
                return null;
            }
            if ("excl.Dropped".equalsIgnoreCase(normalized)
                    || "EXCL_DROPPED".equalsIgnoreCase(normalized)) {
                excludeDropped = true;
                continue;
            }
            actualCodes.add(normalized);
        }

        if (!actualCodes.isEmpty()) {
            return nodeMeasure.measureStatusCode.in(actualCodes);
        }
        if (excludeDropped) {
            return nodeMeasure.measureStatusCode.ne(ComMeasureStatusCode.DROP.getCode());
        }
        return null;
    }

    private BooleanExpression yearPredicate(Expression<Integer> yearExpr, ReportFilters filters) {
        if (filters == null || filters.getPotentialYears() == null || filters.getPotentialYears().isEmpty()) {
            return null;
        }
        return ((com.querydsl.core.types.dsl.NumberPath<Integer>) yearExpr).in(filters.getPotentialYears());
    }

    private BooleanExpression previousLevelCondition(QMeasureApproval measureApproval) {
        return nodeMeasure.measureLevelCode.eq("02").and(measureApproval.measureLevelCode.eq("01"))
                .or(nodeMeasure.measureLevelCode.eq("03").and(measureApproval.measureLevelCode.eq("02")))
                .or(nodeMeasure.measureLevelCode.eq("04").and(measureApproval.measureLevelCode.eq("03")));
    }

    private StringExpression preferredName(Expression<String> nameEnExpr, Expression<String> nameExpr) {
        return com.querydsl.core.types.dsl.Expressions.stringTemplate("coalesce({0}, {1})", nameEnExpr, nameExpr);
    }

    private StringExpression coalesce(Expression<String> first, Expression<String> second) {
        return com.querydsl.core.types.dsl.Expressions.stringTemplate("coalesce({0}, {1})", first, second);
    }

    private StringExpression coalesce(Expression<String> first, Expression<String> second, Expression<String> third) {
        return com.querydsl.core.types.dsl.Expressions.stringTemplate("coalesce({0}, {1}, {2})", first, second, third);
    }

    private String buildAccountKey(String accountCode, String accountMediumName) {
        if ("AC0052".equals(accountCode)) {
            String name = (accountMediumName != null) ? accountMediumName : "";
            return accountCode + "\u0001" + name;
        }
        if (accountCode != null && !accountCode.isBlank()) {
            return accountCode;
        }
        if (accountMediumName != null && !accountMediumName.isBlank()) {
            return accountMediumName;
        }
        return "__EMPTY_ACCOUNT__";
    }

    private String resolveMeasureLevelName(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return null;
        }
        return switch (measureLevelCode) {
            case "00" -> "IL0";
            case "01" -> "IL1";
            case "02" -> "IL2";
            case "03" -> "IL3";
            case "04" -> "IL4";
            default -> measureLevelCode;
        };
    }

    private String resolveMeasureStatusName(String measureStatusCode) {
        if (measureStatusCode == null || measureStatusCode.isBlank()) {
            return null;
        }
        return switch (measureStatusCode) {
            case "00" -> "Started";
            case "01" -> "Completed";
            case "02" -> "Dropped";
            case "04" -> "Not Started";
            default -> measureStatusCode;
        };
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
