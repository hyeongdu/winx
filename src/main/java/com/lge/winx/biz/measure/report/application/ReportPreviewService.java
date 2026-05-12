package com.lge.winx.biz.measure.report.application;

import com.lge.winx.biz.measure.dashboard.application.DashboardCurrencyConverter;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadPotentialAccountRules;
import com.lge.winx.biz.measure.report.api.dto.ReportFilters;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewColumn;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewRequest;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewResponse;
import com.lge.winx.biz.measure.report.application.port.ReportPreviewUseCase;
import com.lge.winx.biz.measure.report.persistence.port.ReportPreviewQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportPreviewService implements ReportPreviewUseCase {

    private static final String VIEW_PNL_IMPACT = "P&L Impact";
    private static final String VIEW_OTHERS_KPIS = "Others(KPIs)";
    private static final String SCENARIO_PLAN = "Plan";
    private static final String SCENARIO_ACT_FC = "Act/FC";
    private static final List<String> PERIODS = List.of(
            "Year", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec");

    private final ReportPreviewQueryPort reportPreviewQueryPort;
    private final DashboardCurrencyConverter dashboardCurrencyConverter;

    @Override
    public ReportPreviewResponse getReportPreview(ReportPreviewRequest request) {
        Long viewerMemberId = ContextInfoUtil.getContextMemberNoToLong();
        ReportPreviewQueryPort.ReportPreviewRawData rawData =
                reportPreviewQueryPort.findPreviewData(request, viewerMemberId);
        if (rawData.measures().isEmpty()) {
            return new ReportPreviewResponse(Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        }

        Map<Long, ReportPreviewQueryPort.MeasureBaseRow> measureById = new LinkedHashMap<>();
        for (ReportPreviewQueryPort.MeasureBaseRow measure : rawData.measures()) {
            measureById.put(measure.nodeMeasureId(), measure);
        }

        Map<Long, List<ReportPreviewQueryPort.TaskRow>> tasksByMeasure = groupTasksByMeasure(rawData.tasks());
        NormalizedOptions options = normalizeOptions(request.getFilters(), rawData);
        List<PotentialDimension> activeDimensions = resolveActiveDimensions(request.getColumnFields());
        Map<Integer, DashboardCurrencyConverter.RequestContext> fxContextByYear = new LinkedHashMap<>();

        boolean includePotentialMatrix = shouldIncludePotentialMatrix(request, options);
        boolean expandByAccount = shouldExpandByAccount(request, includePotentialMatrix);
        boolean expandByTask = shouldExpandByTask(request.getRowFields());
        Map<DynamicPotentialKey, MonthlyAmounts> potentialAmounts = aggregatePotential(rawData, request, options, fxContextByYear, activeDimensions, expandByAccount);
        List<RowSeed> rowSeeds = buildRowSeeds(measureById, rawData, expandByAccount, options.selectedViews());
        List<StaticColumnDef> staticColumns = resolveStaticColumns(request.getRowFields());
        List<ReportPreviewColumn> columns = buildColumns(staticColumns, options, includePotentialMatrix, activeDimensions);
        List<Map<String, Object>> rows = buildRows(rowSeeds, measureById, tasksByMeasure, expandByTask, staticColumns, columns, potentialAmounts, activeDimensions);
        List<String> headers = columns.stream()
                .map(ReportPreviewColumn::getKey)
                .toList();

        return new ReportPreviewResponse(headers, columns, rows);
    }

    private Map<Long, List<ReportPreviewQueryPort.TaskRow>> groupTasksByMeasure(List<ReportPreviewQueryPort.TaskRow> tasks) {
        Map<Long, List<ReportPreviewQueryPort.TaskRow>> result = new LinkedHashMap<>();
        for (ReportPreviewQueryPort.TaskRow task : tasks) {
            result.computeIfAbsent(task.nodeMeasureId(), k -> new ArrayList<>()).add(task);
        }
        return result;
    }

    private NormalizedOptions normalizeOptions(
            ReportFilters filters,
            ReportPreviewQueryPort.ReportPreviewRawData rawData) {
        CurrencyCode targetCurrency = resolveTargetCurrency(filters);
        BigDecimal displayDivisor = resolveDisplayDivisor(targetCurrency);
        List<String> selectedViews = resolveSelectedViews(filters);
        List<String> selectedScenarios = resolveSelectedScenarios(filters);
        List<Integer> selectedYears = resolveSelectedYears(filters, rawData);
        return new NormalizedOptions(targetCurrency, displayDivisor, selectedViews, selectedScenarios, selectedYears);
    }

    private CurrencyCode resolveTargetCurrency(ReportFilters filters) {
        String raw = filters == null ? null : filters.getCurrencyCode();
        if (raw == null || raw.isBlank()) {
            return CurrencyCode.KRW;
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() >= 3) {
            normalized = normalized.substring(0, 3);
        }
        try {
            return CurrencyCode.fromCode(normalized);
        } catch (IllegalArgumentException ignored) {
            return CurrencyCode.KRW;
        }
    }

    private BigDecimal resolveDisplayDivisor(CurrencyCode targetCurrency) {
        if (targetCurrency == CurrencyCode.KRW) {
            return new BigDecimal("1000000");
        }
        return new BigDecimal("1000");
    }

    private List<String> resolveSelectedViews(ReportFilters filters) {
        String raw = filters == null ? null : filters.getPotentialView();
        if (raw == null || raw.isBlank() || "ALL".equalsIgnoreCase(raw)) {
            return List.of(VIEW_PNL_IMPACT, VIEW_OTHERS_KPIS);
        }

        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("others")) {
            return List.of(VIEW_OTHERS_KPIS);
        }
        return List.of(VIEW_PNL_IMPACT);
    }

    private List<String> resolveSelectedScenarios(ReportFilters filters) {
        String raw = filters == null ? null : filters.getPotentialScenario();
        if (raw == null || raw.isBlank() || "ALL".equalsIgnoreCase(raw)) {
            return List.of(SCENARIO_PLAN, SCENARIO_ACT_FC);
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (normalized.contains("PLAN")) {
            return List.of(SCENARIO_PLAN);
        }
        if (normalized.contains("ACT")) {
            return List.of(SCENARIO_ACT_FC);
        }
        return List.of(SCENARIO_PLAN, SCENARIO_ACT_FC);
    }

    private List<Integer> resolveSelectedYears(
            ReportFilters filters,
            ReportPreviewQueryPort.ReportPreviewRawData rawData) {
        if (filters != null && filters.getPotentialYears() != null && !filters.getPotentialYears().isEmpty()) {
            return filters.getPotentialYears().stream()
                    .distinct()
                    .sorted()
                    .toList();
        }

        Set<Integer> years = new LinkedHashSet<>();
        rawData.planAmounts().stream()
                .map(ReportPreviewQueryPort.PotentialAmountRow::year)
                .filter(year -> year != null)
                .sorted()
                .forEach(years::add);
        rawData.actFcAmounts().stream()
                .map(ReportPreviewQueryPort.PotentialAmountRow::year)
                .filter(year -> year != null)
                .sorted()
                .forEach(years::add);
        return new ArrayList<>(years);
    }

    private Map<DynamicPotentialKey, MonthlyAmounts> aggregatePotential(
            ReportPreviewQueryPort.ReportPreviewRawData rawData,
            ReportPreviewRequest request,
            NormalizedOptions options,
            Map<Integer, DashboardCurrencyConverter.RequestContext> fxContextByYear,
            List<PotentialDimension> activeDimensions,
            boolean expandByAccount) {
        Map<DynamicPotentialKey, MonthlyAmounts> result = new LinkedHashMap<>();
        aggregateScenario(result, rawData.planAmounts(), SCENARIO_PLAN, request, options, fxContextByYear, activeDimensions, expandByAccount);
        aggregateScenario(result, rawData.actFcAmounts(), SCENARIO_ACT_FC, request, options, fxContextByYear, activeDimensions, expandByAccount);
        return result;
    }

    private void aggregateScenario(
            Map<DynamicPotentialKey, MonthlyAmounts> target,
            List<ReportPreviewQueryPort.PotentialAmountRow> rows,
            String scenario,
            ReportPreviewRequest request,
            NormalizedOptions options,
            Map<Integer, DashboardCurrencyConverter.RequestContext> fxContextByYear,
            List<PotentialDimension> activeDimensions,
            boolean expandByAccount) {
        if (!options.selectedScenarios().contains(scenario)) {
            return;
        }

        for (ReportPreviewQueryPort.PotentialAmountRow row : rows) {
            if (row.year() == null || !options.selectedYears().contains(row.year())) {
                continue;
            }

            String view = classifyView(row);
            if (!options.selectedViews().contains(view)) {
                continue;
            }

            DashboardCurrencyConverter.RequestContext fxContext = fxContextByYear.computeIfAbsent(
                    row.year(),
                    year -> dashboardCurrencyConverter.newContext(
                            request.getNodeBusinessId(),
                            year,
                            options.targetCurrency()));
            List<BigDecimal> convertedMonthly = fxContext.convertMonthly(row.sourceCurrencyCode(), toMonthlyList(row));
            List<BigDecimal> scaledMonthly = convertedMonthly.stream()
                    .map(amount -> scaleForDisplay(amount, options.displayDivisor()))
                    .toList();

            Map<PotentialDimension, Object> values = new LinkedHashMap<>();
            for (PotentialDimension dim : activeDimensions) {
                switch (dim) {
                    case VIEW -> values.put(dim, view);
                    case SCENARIO -> values.put(dim, scenario);
                    case YEAR -> values.put(dim, row.year());
                }
            }

            if (!expandByAccount && isSuppressedWhenCollapsed(row)) {
                continue;
            }
            String effectiveAccountKey = expandByAccount ? row.accountKey() : null;
            DynamicPotentialKey key = new DynamicPotentialKey(row.nodeMeasureId(), effectiveAccountKey, values);
            target.merge(key, MonthlyAmounts.of(scaledMonthly), MonthlyAmounts::merge);
        }
    }

    private String classifyView(ReportPreviewQueryPort.PotentialAmountRow row) {
        if (MassUploadPotentialAccountRules.isOthersKpisAccountLarge(row.accountLargeCode())
                || MassUploadPotentialAccountRules.isOthersKpisAccountLarge(row.accountLargeName())) {
            return VIEW_OTHERS_KPIS;
        }
        return VIEW_PNL_IMPACT;
    }

    private List<RowSeed> buildRowSeeds(
            Map<Long, ReportPreviewQueryPort.MeasureBaseRow> measureById,
            ReportPreviewQueryPort.ReportPreviewRawData rawData,
            boolean expandByAccount,
            List<String> selectedViews) {
        if (!expandByAccount) {
            return measureById.values().stream()
                    .map(measure -> new RowSeed(measure.nodeMeasureId(), null, null, null, measure.inputCurrencyCode()))
                    .toList();
        }

        Map<RowSeedKey, RowSeed> rowSeedMap = new LinkedHashMap<>();
        addPotentialSeeds(rowSeedMap, rawData.planAmounts(), selectedViews);
        addPotentialSeeds(rowSeedMap, rawData.actFcAmounts(), selectedViews);

        List<RowSeed> result = new ArrayList<>();
        for (ReportPreviewQueryPort.MeasureBaseRow measure : measureById.values()) {
            List<RowSeed> seeds = rowSeedMap.values().stream()
                    .filter(seed -> seed.nodeMeasureId().equals(measure.nodeMeasureId()))
                    .sorted(Comparator
                            .comparing(RowSeed::accountLargeName, Comparator.nullsLast(String::compareToIgnoreCase))
                            .thenComparing(RowSeed::accountMediumName, Comparator.nullsLast(String::compareToIgnoreCase)))
                    .toList();
            if (seeds.isEmpty()) {
                result.add(new RowSeed(measure.nodeMeasureId(), null, null, null, measure.inputCurrencyCode()));
            } else {
                result.addAll(seeds);
            }
        }
        return result;
    }

    private void addPotentialSeeds(
            Map<RowSeedKey, RowSeed> rowSeedMap,
            List<ReportPreviewQueryPort.PotentialAmountRow> rows,
            List<String> selectedViews) {
        for (ReportPreviewQueryPort.PotentialAmountRow row : rows) {
            if (!selectedViews.contains(classifyView(row))) {
                continue;
            }
            RowSeedKey key = new RowSeedKey(row.nodeMeasureId(), row.accountKey());
            rowSeedMap.putIfAbsent(key, new RowSeed(
                    row.nodeMeasureId(),
                    row.accountKey(),
                    row.accountLargeName(),
                    row.accountMediumName(),
                    row.sourceCurrencyCode()));
        }
    }

    /** AC0006(large)/AC0051(medium): Account 미선택 시 목록에서 완전 제외 */
    private boolean isSuppressedWhenCollapsed(ReportPreviewQueryPort.PotentialAmountRow row) {
        if ("AC0006".equals(row.accountLargeCode())) {
            return true;
        }
        return "AC0051".equals(row.accountKey());
    }


    private boolean shouldIncludePotentialMatrix(ReportPreviewRequest request, NormalizedOptions options) {
        return request.getColumnFields() != null && !request.getColumnFields().isEmpty();
    }

    private boolean hasPotentialFilterSelection(ReportFilters filters) {
        if (filters == null) {
            return false;
        }
        return (filters.getPotentialScenario() != null && !filters.getPotentialScenario().isBlank())
                || (filters.getPotentialView() != null && !filters.getPotentialView().isBlank())
                || (filters.getPotentialYears() != null && !filters.getPotentialYears().isEmpty());
    }

    private boolean shouldExpandByAccount(ReportPreviewRequest request, boolean includePotentialMatrix) {
        if (request.getRowFields() == null) {
            return false;
        }
        for (String field : request.getRowFields()) {
            String normalized = normalizeField(field);
            if ("accountlarge".equals(normalized)
                    || "accountmedium".equals(normalized)
                    || "inputcurrency".equals(normalized)
                    || "potentialview".equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldExpandByTask(List<String> rowFields) {
        if (rowFields == null) {
            return false;
        }
        for (String field : rowFields) {
            String normalized = normalizeField(field);
            if ("taskno".equals(normalized)
                    || "actionplan".equals(normalized) || "taskaction".equals(normalized)
                    || "issuesandremarks".equals(normalized)
                    || "taskstatus".equals(normalized)
                    || "startdateplan".equals(normalized)
                    || "enddateplan".equals(normalized)
                    || "startdateactfc".equals(normalized)
                    || "enddateactfc".equals(normalized)
                    || "signaltask".equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    private List<StaticColumnDef> resolveStaticColumns(List<String> rowFields) {
        List<StaticColumnDef> columns = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        if (rowFields == null || rowFields.isEmpty()) {
            columns.add(staticColumn("Measure ID", ctx -> ctx.base().measureId()));
            return columns;
        }

        for (String field : rowFields) {
            StaticColumnDef column = resolveStaticColumn(field);
            if (column == null || !seen.add(column.key())) {
                continue;
            }
            columns.add(column);
        }

        if (columns.isEmpty()) {
            columns.add(staticColumn("Measure ID", ctx -> ctx.base().measureId()));
        }
        return columns;
    }

    private StaticColumnDef resolveStaticColumn(String rawField) {
        String field = normalizeField(rawField);
        return switch (field) {
            case "measureid" -> staticColumn("Measure ID", ctx -> ctx.base().measureId());
            case "module", "modulename" -> staticColumn("Module", ctx -> ctx.base().moduleName());
            case "workstream", "workstreamname" -> staticColumn("Workstream", ctx -> ctx.base().workstreamName());
            case "project", "projectname" -> staticColumn("Project", ctx -> ctx.base().projectName());
            case "initiative", "initiativename" -> staticColumn("Initiative", ctx -> ctx.base().initiativeName());
            case "measurename" -> staticColumn("Measure Name", ctx -> ctx.base().measureName());
            case "legalentity", "legalentityname" -> staticColumn("Legal Entity", ctx -> ctx.base().legalEntityName());
            case "department", "departmentname" -> staticColumn("Department", ctx -> ctx.base().departmentName());
            case "measureowner", "measureownername" -> staticColumn("Measure Owner", ctx -> ctx.base().measureOwnerName());
            case "startyear" -> staticColumn("Start Year", ctx -> ctx.base().startYear());
            case "endyear" -> staticColumn("End Year", ctx -> ctx.base().endYear());
            case "measuretype" -> staticColumn("Measure Type", ctx -> ctx.base().measureTypeName());
            case "frequency" -> staticColumn("Frequency", ctx -> ctx.base().frequencyName());
            case "customized" -> staticColumn("Customized", ctx -> ctx.base().customizedName());
            case "implementationlevel" -> staticColumn("Implementation Level", ctx -> ctx.base().implementationLevelName());
            case "status", "statusname" -> staticColumn("Status", ctx -> ctx.base().statusName());
            case "creationdate" -> staticColumn("Creation Date", ctx -> toDate(ctx.base().creationDate()));
            case "approveddate" -> staticColumn("Approved Date", ctx -> toDate(ctx.base().approvedDate()));
            case "lastupdatedate" -> staticColumn("Last Update Date", ctx -> toDate(ctx.base().lastUpdateDate()));
            case "submissiondate" -> staticColumn("Submission Date", ctx -> toDate(ctx.base().submissionDate()));
            case "monthlysubmission" -> staticColumn("Monthly Submission",
                    ctx -> ctx.base().submissionDate() == null ? "Not Submitted" : "Submitted");
            case "measuredescription" -> staticColumn("Measure Description", ctx -> ctx.base().measureDescription());
            case "assumptionofmeasure" -> staticColumn("Assumption of Measure", ctx -> ctx.base().assumptionOfMeasure());
            case "moduleleader" -> staticColumn("Module Leader", ctx -> ctx.base().moduleLeaderName());
            case "controller" -> staticColumn("Controller", ctx -> ctx.base().controllerName());
            case "ohaccount" -> staticColumn("OH Account", ctx -> ctx.base().ohAccountName());
            case "accountlarge" -> staticColumn("Account(Large)", ctx -> ctx.rowSeed().accountLargeName());
            case "accountmedium" -> staticColumn("Account(Medium)", ctx -> ctx.rowSeed().accountMediumName());
            case "inputcurrency" -> staticColumn("Input Currency",
                    ctx -> firstNonBlank(ctx.rowSeed().sourceCurrencyCode(), ctx.base().inputCurrencyCode()));
            case "potentialview" -> staticColumn("Potential View", ctx -> resolveRowPotentialView(ctx.rowSeed()));
            case "taskno" -> staticColumn("Task No", ctx -> ctx.task() == null ? null : ctx.task().taskNo());
            case "actionplan", "taskaction" -> staticColumn("Action Plan", ctx -> ctx.task() == null ? null : ctx.task().actionPlan());
            case "issuesandremarks" -> staticColumn("Issues & Remarks",
                    ctx -> ctx.task() == null ? null : ctx.task().issuesAndRemarks());
            case "taskstatus" -> staticColumn("Task Status", ctx -> ctx.task() == null ? null : ctx.task().taskStatusName());
            case "startdateplan" -> staticColumn("Start date (Plan)",
                    ctx -> ctx.task() == null ? null : ctx.task().startDatePlan());
            case "enddateplan" -> staticColumn("End date (Plan)",
                    ctx -> ctx.task() == null ? null : ctx.task().endDatePlan());
            case "startdateactfc" -> staticColumn("Start date (Act/FC)",
                    ctx -> ctx.task() == null ? null : ctx.task().startDateActFc());
            case "enddateactfc" -> staticColumn("End date (Act/FC)",
                    ctx -> ctx.task() == null ? null : ctx.task().endDateActFc());
            case "signaltask" -> staticColumn("Signal(Task)", ctx -> ctx.task() == null ? null : "GREEN");
            case "signalpotential" -> staticColumn("Signal(Potential)",
                    ctx -> ctx.rowSeed().accountKey() == null ? null : "GREEN");
            default -> null;
        };
    }

    private List<ReportPreviewColumn> buildColumns(
            List<StaticColumnDef> staticColumns,
            NormalizedOptions options,
            boolean includePotentialMatrix,
            List<PotentialDimension> activeDimensions) {
        List<ReportPreviewColumn> columns = new ArrayList<>();
        for (StaticColumnDef staticColumn : staticColumns) {
            columns.add(new ReportPreviewColumn(staticColumn.key(), staticColumn.key(), null, null, null));
        }

        if (!includePotentialMatrix) {
            return columns;
        }

        buildDynamicColumnsRecursive(columns, activeDimensions, 0, new LinkedHashMap<>(), options);
        return columns;
    }

    private void buildDynamicColumnsRecursive(
            List<ReportPreviewColumn> target,
            List<PotentialDimension> dims,
            int dimIndex,
            Map<PotentialDimension, Object> currentPath,
            NormalizedOptions options) {
        if (dimIndex >= dims.size()) {
            for (String period : PERIODS) {
                String key = buildDynamicColumnKey(currentPath, period);
                String g1 = formatGroupValue(currentPath, dims, 0);
                String g2 = formatGroupValue(currentPath, dims, 1);
                String g3 = formatGroupValue(currentPath, dims, 2);
                target.add(new ReportPreviewColumn(key, period, g1, g2, g3));
            }
            return;
        }

        PotentialDimension dim = dims.get(dimIndex);
        List<Object> values = resolveDimensionValues(dim, options);
        for (Object value : values) {
            currentPath.put(dim, value);
            buildDynamicColumnsRecursive(target, dims, dimIndex + 1, currentPath, options);
            currentPath.remove(dim);
        }
    }

    private List<Object> resolveDimensionValues(PotentialDimension dim, NormalizedOptions options) {
        return switch (dim) {
            case VIEW -> new ArrayList<>(options.selectedViews());
            case SCENARIO -> new ArrayList<>(options.selectedScenarios());
            case YEAR -> new ArrayList<>(options.selectedYears());
        };
    }

    private String formatGroupValue(Map<PotentialDimension, Object> path, List<PotentialDimension> dims, int index) {
        if (index >= dims.size()) {
            return null;
        }
        PotentialDimension dim = dims.get(index);
        Object val = path.get(dim);
        if (val == null) {
            return null;
        }
        return dim == PotentialDimension.YEAR ? "Y" + val : val.toString();
    }

    private List<Map<String, Object>> buildRows(
            List<RowSeed> rowSeeds,
            Map<Long, ReportPreviewQueryPort.MeasureBaseRow> measureById,
            Map<Long, List<ReportPreviewQueryPort.TaskRow>> tasksByMeasure,
            boolean expandByTask,
            List<StaticColumnDef> staticColumns,
            List<ReportPreviewColumn> columns,
            Map<DynamicPotentialKey, MonthlyAmounts> potentialAmounts,
            List<PotentialDimension> activeDimensions) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RowSeed rowSeed : rowSeeds) {
            ReportPreviewQueryPort.MeasureBaseRow base = measureById.get(rowSeed.nodeMeasureId());
            List<ReportPreviewQueryPort.TaskRow> tasks = tasksByMeasure.getOrDefault(rowSeed.nodeMeasureId(), List.of());

            List<ReportPreviewQueryPort.TaskRow> taskIter;
            if (expandByTask) {
                if (tasks.isEmpty()) {
                    continue;
                }
                taskIter = tasks;
            } else {
                taskIter = Collections.singletonList(tasks.isEmpty() ? null : tasks.get(0));
            }

            for (ReportPreviewQueryPort.TaskRow task : taskIter) {
                RowContext context = new RowContext(base, task, rowSeed);
                Map<String, Object> row = new LinkedHashMap<>();

                for (StaticColumnDef staticColumn : staticColumns) {
                    row.put(staticColumn.key(), staticColumn.extractor().extract(context));
                }

                for (ReportPreviewColumn column : columns) {
                    if (column.getGroup1() == null) {
                        continue; // Skip static columns
                    }

                    Map<PotentialDimension, Object> values = new LinkedHashMap<>();
                    extractDimensionValues(column, activeDimensions, values);
                    DynamicPotentialKey key = new DynamicPotentialKey(rowSeed.nodeMeasureId(), rowSeed.accountKey(), values);
                    MonthlyAmounts amounts = potentialAmounts.get(key);
                    row.put(column.getKey(), amounts == null ? BigDecimal.ZERO : amounts.value(column.getLabel()));
                }

                rows.add(row);
            }
        }
        return rows;
    }

    private boolean isPotentialColumnKey(String key) {
        return key != null && key.contains(" / ");
    }

    private void extractDimensionValues(ReportPreviewColumn column, List<PotentialDimension> dims, Map<PotentialDimension, Object> target) {
        if (dims.size() >= 1) target.put(dims.get(0), parseGroupValue(dims.get(0), column.getGroup1()));
        if (dims.size() >= 2) target.put(dims.get(1), parseGroupValue(dims.get(1), column.getGroup2()));
        if (dims.size() >= 3) target.put(dims.get(2), parseGroupValue(dims.get(2), column.getGroup3()));
    }

    private Object parseGroupValue(PotentialDimension dim, String val) {
        if (val == null) return null;
        if (dim == PotentialDimension.YEAR) return parseYear(val);
        return val;
    }

    private List<PotentialDimension> resolveActiveDimensions(List<String> columnFields) {
        if (columnFields == null || columnFields.isEmpty()) {
            return List.of(PotentialDimension.VIEW, PotentialDimension.SCENARIO, PotentialDimension.YEAR);
        }

        List<PotentialDimension> result = new ArrayList<>();
        for (String field : columnFields) {
            String normalized = normalizeField(field);
            switch (normalized) {
                case "potentialview" -> result.add(PotentialDimension.VIEW);
                case "potentialscenario" -> result.add(PotentialDimension.SCENARIO);
                case "potentialyear" -> result.add(PotentialDimension.YEAR);
            }
        }

        if (result.isEmpty()) {
            return List.of(PotentialDimension.VIEW, PotentialDimension.SCENARIO, PotentialDimension.YEAR);
        }
        return result;
    }

    private String resolveRowPotentialView(RowSeed rowSeed) {
        if (rowSeed.accountLargeName() == null && rowSeed.accountKey() == null) {
            return null;
        }
        if (MassUploadPotentialAccountRules.isOthersKpisAccountLarge(rowSeed.accountLargeName())) {
            return VIEW_OTHERS_KPIS;
        }
        return VIEW_PNL_IMPACT;
    }

    private List<BigDecimal> toMonthlyList(ReportPreviewQueryPort.PotentialAmountRow row) {
        return List.of(
                zeroIfNull(row.jan()),
                zeroIfNull(row.feb()),
                zeroIfNull(row.mar()),
                zeroIfNull(row.apr()),
                zeroIfNull(row.may()),
                zeroIfNull(row.jun()),
                zeroIfNull(row.jul()),
                zeroIfNull(row.aug()),
                zeroIfNull(row.sep()),
                zeroIfNull(row.oct()),
                zeroIfNull(row.nov()),
                zeroIfNull(row.dec()));
    }

    private BigDecimal scaleForDisplay(BigDecimal amount, BigDecimal divisor) {
        if (amount == null) {
            return BigDecimal.ZERO;
        }
        if (divisor == null || BigDecimal.ONE.compareTo(divisor) == 0) {
            return normalizeDecimal(amount);
        }
        return normalizeDecimal(amount.divide(divisor, 4, RoundingMode.HALF_UP));
    }

    private BigDecimal normalizeDecimal(BigDecimal value) {
        if (value == null) {
            return null;
        }
        // 추후 소수점 자리수 제한 적용 가능성 있음 (피드백 시 아래 주석 해제 후 사용)
        // BigDecimal normalized = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        // return normalized.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : normalized;
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : stripped;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String buildDynamicColumnKey(Map<PotentialDimension, Object> path, String period) {
        StringBuilder sb = new StringBuilder();
        for (Object val : path.values()) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append(val instanceof Integer ? "Y" + val : val);
        }
        if (sb.length() > 0) sb.append(" / ");
        sb.append(period);
        return sb.toString();
    }

    private Integer parseYear(String yearLabel) {
        if (yearLabel == null || yearLabel.isBlank()) {
            return null;
        }
        String normalized = yearLabel.toUpperCase(Locale.ROOT).replace("Y", "").trim();
        return Integer.parseInt(normalized);
    }

    private String normalizeField(String field) {
        if (field == null) {
            return "";
        }
        return field.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private LocalDate toDate(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.toLocalDate();
    }

    private StaticColumnDef staticColumn(String key, FieldExtractor extractor) {
        return new StaticColumnDef(key, extractor);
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

    private record StaticColumnDef(String key, FieldExtractor extractor) {
    }

    @FunctionalInterface
    private interface FieldExtractor {
        Object extract(RowContext context);
    }

    private record RowContext(
            ReportPreviewQueryPort.MeasureBaseRow base,
            ReportPreviewQueryPort.TaskRow task,
            RowSeed rowSeed) {
    }

    private record RowSeed(
            Long nodeMeasureId,
            String accountKey,
            String accountLargeName,
            String accountMediumName,
            String sourceCurrencyCode) {
    }

    private record RowSeedKey(Long nodeMeasureId, String accountKey) {
    }

    private enum PotentialDimension {
        VIEW, SCENARIO, YEAR
    }

    private record DynamicPotentialKey(
            Long nodeMeasureId,
            String accountKey,
            Map<PotentialDimension, Object> dimensionValues) {
    }

    private record NormalizedOptions(
            CurrencyCode targetCurrency,
            BigDecimal displayDivisor,
            List<String> selectedViews,
            List<String> selectedScenarios,
            List<Integer> selectedYears) {
    }

    private record MonthlyAmounts(List<BigDecimal> monthlyValues) {

        static MonthlyAmounts of(List<BigDecimal> monthlyValues) {
            return new MonthlyAmounts(new ArrayList<>(monthlyValues));
        }

        MonthlyAmounts merge(MonthlyAmounts other) {
            List<BigDecimal> merged = new ArrayList<>(12);
            for (int i = 0; i < 12; i++) {
                BigDecimal left = i < monthlyValues.size() ? monthlyValues.get(i) : BigDecimal.ZERO;
                BigDecimal right = i < other.monthlyValues.size() ? other.monthlyValues.get(i) : BigDecimal.ZERO;
                merged.add(left.add(right));
            }
            return new MonthlyAmounts(merged);
        }

        Object value(String period) {
            return switch (period) {
                case "Year" -> monthlyValues.stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .stripTrailingZeros();
                case "Jan" -> monthlyValues.get(0);
                case "Feb" -> monthlyValues.get(1);
                case "Mar" -> monthlyValues.get(2);
                case "Apr" -> monthlyValues.get(3);
                case "May" -> monthlyValues.get(4);
                case "Jun" -> monthlyValues.get(5);
                case "Jul" -> monthlyValues.get(6);
                case "Aug" -> monthlyValues.get(7);
                case "Sep" -> monthlyValues.get(8);
                case "Oct" -> monthlyValues.get(9);
                case "Nov" -> monthlyValues.get(10);
                case "Dec" -> monthlyValues.get(11);
                default -> null;
            };
        }
    }
}
