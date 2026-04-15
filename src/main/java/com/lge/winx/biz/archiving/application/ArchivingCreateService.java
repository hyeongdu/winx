package com.lge.winx.biz.archiving.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.attachment.application.dto.GeneratedFileCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.archiving.api.dto.ArchivingCreateResponse;
import com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse;
import com.lge.winx.biz.archiving.api.dto.CreateArchivingRequest;
import com.lge.winx.biz.archiving.application.port.ArchivingCreateUseCase;
import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.repository.*;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ArchivingCreateService implements ArchivingCreateUseCase {

    private final com.lge.winx.biz.archiving.persistence.repository.ArchivingRepository archivingRepository;
    private final com.lge.winx.biz.syslog.application.port.ArchivingSystemLogUseCase archivingSystemLogUseCase;
    private final MeasureAnnualForecastSnapshotSaveUseCase measureAnnualForecastSnapshotSaveUseCase;
    
    // Snapshot에 필요한 Repository들 주입
    private final NodeMeasureRepository nodeMeasureRepository;
    private final MeasureTaskRepository measureTaskRepository;
    private final MeasurePotentialRepository measurePotentialRepository;
    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;
    private final MeasureSubmissionRepository measureSubmissionRepository;
    private final MeasurePotentialPlanRepository measurePotentialPlanRepository;
    private final MeasurePotentialPlanDetailRepository measurePotentialPlanDetailRepository;
    private final com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository measureAccountJpaRepository;
    private final com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort initiativeContextQueryPort;
    private final com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort nodeStaffingUserQueryPort;
    private final com.lge.winx.common.application.port.ComCodeQueryUseCase comCodeQueryUseCase;
    private final com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase lookUpCodeQueryUseCase;
    private final AttachmentCommandUseCase attachmentCommandUseCase;
    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;
    private final com.lge.winx.fx.persistence.repository.ExchangeRateJpaRepository exchangeRateJpaRepository;
    private final ArchivingMonthlySubmissionFetcher archivingMonthlySubmissionFetcher;
    private final ObjectMapper objectMapper;

    private static final BigDecimal SCALE_TO_K = BigDecimal.valueOf(1000);
    private static final BigDecimal KRW_DIVISOR = BigDecimal.valueOf(1_000_000);
    private static final int AMOUNT_SCALE = 0;
    private static final String SNAPSHOT_LANG = "en";

    @Override
    public ArchivingCreateResponse createArchiving(CreateArchivingRequest request) {
        log.info("Archive 생성 요청 - archiveName: {}, nodeBusinessId: {}", request.getArchiveName(), request.getNodeBusinessId());

        String regId = ContextInfoUtil.getContextMemberNoToString();

        // 1. isCaptured=true 이면 같은 연도/월의 기존 row capture 필드 초기화
        if (Boolean.TRUE.equals(request.getIsCaptured())
                && request.getCaptureForecastYear() != null
                && request.getCaptureForecastMonth() != null) {
            String year = String.valueOf(request.getCaptureForecastYear());
            String month = String.format("%02d", request.getCaptureForecastMonth());
            List<com.lge.winx.biz.archiving.persistence.entity.Archiving> existing =
                    archivingRepository.findAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonth(
                            request.getNodeBusinessId(), year, month);
            for (com.lge.winx.biz.archiving.persistence.entity.Archiving a : existing) {
                a.setCaptureForecastYear(null);
                a.setCaptureForecastMonth(null);
                a.setIsCaptured(false);
            }
            archivingRepository.saveAll(existing);
            archivingRepository.flush();
        }

        // 2. 아카이빙 메타데이터 먼저 저장 (ID 확보)
        com.lge.winx.biz.archiving.persistence.entity.Archiving archiving = com.lge.winx.biz.archiving.persistence.entity.Archiving.builder()
                .name(request.getArchiveName())
                .nodeBusinessId(request.getNodeBusinessId())
                .captureForecastYear(request.getCaptureForecastYear() != null ? String.valueOf(request.getCaptureForecastYear()) : null)
                .captureForecastMonth(request.getCaptureForecastMonth() != null ? String.format("%02d", request.getCaptureForecastMonth()) : null)
                .isCaptured(request.getIsCaptured())
                .regId(regId)
                .regDtm(java.time.LocalDateTime.now())
                .build();

        com.lge.winx.biz.archiving.persistence.entity.Archiving saved = archivingRepository.save(archiving);

        // 2. 현재 시점의 데이터 스냅샷 생성 및 첨부파일 저장
        byte[] snapshotBytes = createDataSnapshot(request.getNodeBusinessId());
        
        // 파일명에 아카이브 이름 + 일시 + ID 포함 (특수문자 제거)
        String sanitizedName = request.getArchiveName().replaceAll("[^a-zA-Z0-9가-힣]", "_");
        String timestamp = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").format(java.time.LocalDateTime.now());
        String filename = String.format("%s_%s_%d.json", sanitizedName, timestamp, saved.getId());

        GeneratedFileCommand fileCommand = new GeneratedFileCommand(
                AttachmentTypeCode.ARCHIVING.getCode(),
                saved.getId(),
                regId,
                filename,
                snapshotBytes
        );
        attachmentCommandUseCase.saveGeneratedFile(fileCommand);

        // 3. Annual Forecast Snapshot 저장
        if (request.getCaptureForecastMonth() != null && request.getCaptureForecastYear() != null) {
            measureAnnualForecastSnapshotSaveUseCase.save(
                    request.getNodeBusinessId(),
                    request.getCaptureForecastYear(),
                    request.getCaptureForecastMonth()
            );
        }

        // 4. 아카이빙 생성 시스템 로그 저장
        archivingSystemLogUseCase.save(request.getNodeBusinessId());

        return new ArchivingCreateResponse(saved.getId(), saved.getName());
    }

    /**
     * Measure, Potential, Task, Submission 데이터를 모두 긁어서 JSON 스냅샷 바이트 배열을 만든다.
     */
    private byte[] createDataSnapshot(Long nodeBusinessId) {
        List<NodeMeasure> measures = nodeMeasureRepository.findByNodeBusinessIdAndIsActiveTrue(nodeBusinessId);

        List<ArchivingExcelDataResponse.MeasureRow> measureTab = new ArrayList<>();
        // trackingId → [projectName, initiativeName, legalEntity] (monthly submission 탭 enriching용)
        Map<String, String[]> measureContextByTrackingId = new HashMap<>();
        List<ArchivingExcelDataResponse.PotentialRow> potentialTabKrw = new ArrayList<>();
        List<ArchivingExcelDataResponse.PotentialRow> potentialTabUsd = new ArrayList<>();
        List<ArchivingExcelDataResponse.PotentialRow> potentialTabEur = new ArrayList<>();
        List<ArchivingExcelDataResponse.TaskRow> taskTab = new ArrayList<>();
        List<ArchivingExcelDataResponse.SubmissionRow> submissionTab = new ArrayList<>();

        // 24개월 타임라인용 키 생성 (현재 연도 기준 2년, 총 26개 키: 연도별 Y + 12개월)
        int currentYear = LocalDate.now().getYear();
        List<String> timelineKeys = new ArrayList<>();
        for (int y = currentYear; y < currentYear + 2; y++) {
            timelineKeys.add("Y" + y);
            for (int m = 1; m <= 12; m++) {
                timelineKeys.add(String.format("%04d%02d", y, m));
            }
        }

        // FX 환율 사전 조회 (KRW→USD, KRW→EUR) — 루프 밖에서 1회씩만 호출
        Map<Integer, ExchangeRateByYearResponse> usdRateByYear =
                fetchFxRatesByYear(nodeBusinessId, currentYear, currentYear + 1, CurrencyCode.KRW, CurrencyCode.USD);
        Map<Integer, ExchangeRateByYearResponse> eurRateByYear =
                fetchFxRatesByYear(nodeBusinessId, currentYear, currentYear + 1, CurrencyCode.KRW, CurrencyCode.EUR);

        // 계정 매핑 사전 준비
        List<com.lge.winx.biz.lookup.persistence.entity.MeasureAccount> allAccounts = measureAccountJpaRepository.findAll();
        Map<String, com.lge.winx.biz.lookup.persistence.entity.MeasureAccount> accountMap = new HashMap<>();
        for (var acc : allAccounts) {
            accountMap.put(acc.getCode(), acc);
        }

        // 사용자 이름 사전에 가져오기 (성능 최적화)
        Set<Long> userIds = new HashSet<>();
        for (NodeMeasure m : measures) {
            if (m.getMeasureOwnerId() != null) userIds.add(m.getMeasureOwnerId());
            if (m.getModuleLeaderId() != null) userIds.add(m.getModuleLeaderId());
            if (m.getModuleControllerId() != null) userIds.add(m.getModuleControllerId());
        }
        String lang = SNAPSHOT_LANG;

        Map<Long, String> userNameMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            var users = nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(nodeBusinessId, new ArrayList<>(userIds), lang);
            for (var u : users) {
                userNameMap.put(u.getUserId(), u.getUserName());
            }
        }

        Map<String, String> typeMap = new HashMap<>();
        lookUpCodeQueryUseCase.getMeasureType(lang).forEach(c -> typeMap.put(c.getCode(), c.getName()));

        Map<String, String> freqMap = new HashMap<>();
        lookUpCodeQueryUseCase.getMeasureFrequency(lang).forEach(c -> freqMap.put(c.getCode(), c.getName()));

        Map<String, String> custMap = new HashMap<>();
        lookUpCodeQueryUseCase.getMeasureCustomized(lang).forEach(c -> custMap.put(c.getCode(), c.getName()));

        Map<String, String> leMap = new HashMap<>();
        comCodeQueryUseCase.getLegalEntity(lang).forEach(c -> leMap.put(c.getCode(), c.getName()));

        Map<String, String> deptMap = new HashMap<>();
        comCodeQueryUseCase.getDepartment(lang).forEach(c -> deptMap.put(c.getCode(), c.getName()));

        for (NodeMeasure m : measures) {
            // 0. Hierarchy 정보 조회
            String initiativeName = "";
            String projectName = "";
            String workstreamName = "";
            String moduleName = "";
            var contextOpt = initiativeContextQueryPort.findContextByInitiativeId(m.getNodeInitiativeId());
            if (contextOpt.isPresent()) {
                var ctx = contextOpt.get();
                initiativeName = ctx.getInitiativeName();
                projectName = ctx.getProjectName();
                workstreamName = ctx.getWorkstreamName();
                moduleName = ctx.getModuleName();
            }

            // 1-1. Plan Data (measure_potential_plan_detail)
            List<MeasurePotentialPlan> plans = measurePotentialPlanRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            for (MeasurePotentialPlan p : plans) {
                List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailRepository.findByMeasurePotentialPlanId(p.getId());

                String acc1 = "";
                String acc2 = "";
                var acc = accountMap.get(p.getMeasureAccountCode());
                if (acc != null) {
                    boolean isOthersKpisChild = com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode()
                            .equals(p.getMeasureAccountCode());
                    if (acc.getParentCode() != null) {
                        var parentAcc = accountMap.get(acc.getParentCode());
                        acc1 = (parentAcc != null) ? parentAcc.getNameEn() : "";
                        acc2 = isOthersKpisChild
                                ? (p.getMeasureAccountName() != null ? p.getMeasureAccountName() : "")
                                : acc.getNameEn();
                    } else {
                        acc1 = acc.getNameEn();
                        acc2 = "-";
                    }
                }

                ArchivingExcelDataResponse.PotentialRow krwRow = buildPotentialRow(m, moduleName, workstreamName, projectName, initiativeName, acc1, acc2, "KRW (백만원)", timelineKeys);
                ArchivingExcelDataResponse.PotentialRow usdRow = buildPotentialRow(m, moduleName, workstreamName, projectName, initiativeName, acc1, acc2, "USD (K$)", timelineKeys);
                ArchivingExcelDataResponse.PotentialRow eurRow = buildPotentialRow(m, moduleName, workstreamName, projectName, initiativeName, acc1, acc2, "EUR (K€)", timelineKeys);

                for (MeasurePotentialPlanDetail d : details) {
                    mapMonthlyDataPlan(krwRow.getMonthlyData(), d.getYear(), d, "(Plan)");
                    mapMonthlyDataPlanFx(usdRow.getMonthlyData(), d.getYear(), d, "(Plan)", usdRateByYear.get(d.getYear()));
                    mapMonthlyDataPlanFx(eurRow.getMonthlyData(), d.getYear(), d, "(Plan)", eurRateByYear.get(d.getYear()));
                }
                potentialTabKrw.add(krwRow);
                potentialTabUsd.add(usdRow);
                potentialTabEur.add(eurRow);
            }

            // 1-2. Act/FC Data (measure_potential_detail)
            List<MeasurePotential> potentials = measurePotentialRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            for (MeasurePotential p : potentials) {
                List<MeasurePotentialDetail> details = measurePotentialDetailRepository.findByMeasurePotentialId(p.getId());

                String acc1 = "";
                String acc2 = "";
                var acc = accountMap.get(p.getMeasureAccountCode());
                if (acc != null) {
                    boolean isOthersKpisChild = com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode()
                            .equals(p.getMeasureAccountCode());
                    if (acc.getParentCode() != null) {
                        var parentAcc = accountMap.get(acc.getParentCode());
                        acc1 = (parentAcc != null) ? parentAcc.getNameEn() : "";
                        acc2 = isOthersKpisChild
                                ? (p.getMeasureAccountName() != null ? p.getMeasureAccountName() : "")
                                : acc.getNameEn();
                    } else {
                        acc1 = acc.getNameEn();
                        acc2 = "-";
                    }
                }

                String finalAcc2 = acc2;
                String finalAcc1 = acc1;

                // 각 탭에서 account2 기준으로 매칭되는 Plan 행에 Act/FC 데이터를 채움
                ArchivingExcelDataResponse.PotentialRow krwRow = findOrCreatePotentialRow(
                        potentialTabKrw, m, moduleName, workstreamName, projectName, initiativeName, finalAcc1, finalAcc2, "KRW (백만원)", timelineKeys);
                ArchivingExcelDataResponse.PotentialRow usdRow = findOrCreatePotentialRow(
                        potentialTabUsd, m, moduleName, workstreamName, projectName, initiativeName, finalAcc1, finalAcc2, "USD (K$)", timelineKeys);
                ArchivingExcelDataResponse.PotentialRow eurRow = findOrCreatePotentialRow(
                        potentialTabEur, m, moduleName, workstreamName, projectName, initiativeName, finalAcc1, finalAcc2, "EUR (K€)", timelineKeys);

                for (MeasurePotentialDetail d : details) {
                    mapMonthlyData(krwRow.getMonthlyData(), d.getYear(), d, "(Act/FC)");
                    mapMonthlyDataFx(usdRow.getMonthlyData(), d.getYear(), d, "(Act/FC)", usdRateByYear.get(d.getYear()));
                    mapMonthlyDataFx(eurRow.getMonthlyData(), d.getYear(), d, "(Act/FC)", eurRateByYear.get(d.getYear()));
                }
            }

            // 2. Task 정보 수집
            List<MeasureTask> tasks = measureTaskRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            for (MeasureTask t : tasks) {
                taskTab.add(ArchivingExcelDataResponse.TaskRow.builder()
                        .measureId(m.getTrackingId())
                        .module(moduleName)
                        .workstream(workstreamName)
                        .project(projectName)
                        .initiative(initiativeName)
                        .measureName(m.getName())
                        .taskNo(t.getTrackingId())
                        .actionPlan(t.getAction())
                        .issuesRemarks(t.getRemarks())
                        .taskStatus(com.lge.winx.common.enums.ComTaskStatusCode.fromCode(t.getTaskStatusCode()).getName())
                        .planStartDate(t.getPlanStartDate())
                        .planEndDate(t.getPlanEndDate())
                        .actStartDate(t.getStartDate())
                        .actEndDate(t.getEndDate())
                        .build());
            }

            // 3. Submission 정보 수집 (최신 데이터 1건 기준)
            Optional<MeasureSubmission> sub = measureSubmissionRepository.findLatestByNodeMeasureId(m.getId());
            if (sub.isPresent()) {
                submissionTab.add(ArchivingExcelDataResponse.SubmissionRow.builder()
                        .measureId(m.getTrackingId())
                        .module(moduleName)
                        .workstream(workstreamName)
                        .project(projectName)
                        .initiative(initiativeName)
                        .measureName(m.getName())
                        .legalEntity(leMap.getOrDefault(m.getMeasureLegalEntityCode(), m.getMeasureLegalEntityCode()))
                        .department(deptMap.getOrDefault(m.getDepartmentCode(), m.getDepartmentCode()))
                        .measureOwner(userNameMap.getOrDefault(m.getMeasureOwnerId(), ""))
                        .implementationLevel(com.lge.winx.common.enums.MeasureLevelCode.fromCode(m.getMeasureLevelCode()).getGateLevelName())
                        .approvedDate(sub.get().getSubmittedDate())
                        .submissionStatus("Submitted")
                        .submissionDate(sub.get().getRegDtm())
                        .comment(sub.get().getComment())
                        .task(tasks.size())
                        .potential(potentials.size())
                        .lastUpdateDate(m.getUpdDtm())
                        .build());
            }

            // 4-0. Monthly Submission 탭 enriching용 context 저장
            measureContextByTrackingId.put(m.getTrackingId(), new String[]{
                    projectName,
                    initiativeName,
                    leMap.getOrDefault(m.getMeasureLegalEntityCode(), m.getMeasureLegalEntityCode())
            });

            // 4. Measure 탭용 요약 행 추가
            var ohAcc = accountMap.get(m.getMeasureAccountCode());
            measureTab.add(ArchivingExcelDataResponse.MeasureRow.builder()
                    .measureId(m.getTrackingId())
                    .module(moduleName)
                    .workstream(workstreamName)
                    .project(projectName)
                    .initiative(initiativeName)
                    .measureName(m.getName())
                    .legalEntity(leMap.getOrDefault(m.getMeasureLegalEntityCode(), m.getMeasureLegalEntityCode()))
                    .department(deptMap.getOrDefault(m.getDepartmentCode(), m.getDepartmentCode()))
                    .measureOwner(userNameMap.getOrDefault(m.getMeasureOwnerId(), ""))
                    .startYear(m.getStartYear())
                    .endYear(m.getEndYear())
                    .measureType(typeMap.getOrDefault(m.getMeasureTypeCode(), m.getMeasureTypeCode()))
                    .frequency(freqMap.getOrDefault(m.getMeasureFrequencyCode(), m.getMeasureFrequencyCode()))
                    .customized(custMap.getOrDefault(m.getMeasureCustomizedCode(), m.getMeasureCustomizedCode()))
                    .measureDescription(m.getDescription())
                    .assumptionOfMeasure(m.getAssumptionOfMeasure())
                    .moduleLeader(userNameMap.getOrDefault(m.getModuleLeaderId(), ""))
                    .controller(userNameMap.getOrDefault(m.getModuleControllerId(), ""))
                    .implementationLevel(com.lge.winx.common.enums.MeasureLevelCode.fromCode(m.getMeasureLevelCode()).getGateLevelName())
                    .status(com.lge.winx.common.enums.ComMeasureStatusCode.fromCode(m.getMeasureStatusCode()).getName())
                    .creationDate(m.getRegDtm())
                    .lastUpdateDate(m.getUpdDtm())
                    .submissionStatus(isSubmissionEligible(m) ? (sub.isPresent() ? "Submitted" : "Not Submitted") : null)
                    .submissionDate(isSubmissionEligible(m) && sub.isPresent() ? sub.get().getRegDtm() : null)
                    .ohAccount(ohAcc != null ? ohAcc.getNameEn() : m.getMeasureAccountCode())
                    .build());
        }

        // 5. FX 탭 — exchange_rate 테이블에서 현재 연도 환율 조회
        Map<String, String> exchangeTypeNameMap = comCodeQueryUseCase.getCodesByGroupCode("exchange_type_code", "en")
                .stream().collect(Collectors.toMap(
                        com.lge.winx.common.api.dto.ComCodeResponse::getCode,
                        com.lge.winx.common.api.dto.ComCodeResponse::getName,
                        (a, b) -> a));
        List<String[]> fxPairs = List.of(
                new String[]{"USD", "KRW"},
                new String[]{"EUR", "KRW"},
                new String[]{"KRW", "USD"},
                new String[]{"KRW", "EUR"});
        List<ArchivingExcelDataResponse.FxRow> fxTab = new ArrayList<>();
        for (String[] pair : fxPairs) {
            List<com.lge.winx.fx.persistence.entity.ExchangeRate> rates =
                    exchangeRateJpaRepository.findRatesWithFallback(
                            currentYear, currentYear, pair[0], pair[1], "01", nodeBusinessId);
            for (com.lge.winx.fx.persistence.entity.ExchangeRate rate : rates) {
                fxTab.add(ArchivingExcelDataResponse.FxRow.builder()
                        .fromCurrency(rate.getFromCurrencyCode())
                        .toCurrency(rate.getToCurrencyCode())
                        .exchangeType(exchangeTypeNameMap.getOrDefault(rate.getExchangeTypeCode(), rate.getExchangeTypeCode()))
                        .jan(rate.getJan()).feb(rate.getFeb()).mar(rate.getMar())
                        .apr(rate.getApr()).may(rate.getMay()).jun(rate.getJun())
                        .jul(rate.getJul()).aug(rate.getAug()).sep(rate.getSep())
                        .oct(rate.getOct()).nov(rate.getNov()).dec(rate.getDec())
                        .build());
            }
        }

        // 6. Monthly Submission 탭 — flat 구조로 변환하여 저장
        List<SubmissionMonitoringSubmissionPageResponse.Item> monthlySubmissionItems =
                archivingMonthlySubmissionFetcher.fetch(nodeBusinessId, SNAPSHOT_LANG);
        log.info("Archive 스냅샷 - monthlySubmissionTab 데이터 건수: {}", monthlySubmissionItems.size());
        List<ArchivingExcelDataResponse.MonthlySubmissionRow> monthlySubmissionTab =
                monthlySubmissionItems.stream().map(item -> {
                    String submissionStatus = null;
                    java.time.LocalDateTime submissionDate = null;
                    if (item.getSubmission() != null) {
                        if (item.getSubmission().getStatus() != null) {
                            String code = item.getSubmission().getStatus().getCode();
                            submissionStatus = "SUBMITTED".equals(code) ? "Submitted" : "Not Submitted";
                        }
                        submissionDate = item.getSubmission().getSubmissionDate();
                    }
                    String comment = null;
                    String taskUpdatedYn = null;
                    String potentialUpdatedYn = null;
                    java.time.LocalDateTime lastUpdateDate = null;
                    if (item.getUpdateStatus() != null) {
                        comment = item.getUpdateStatus().getComment();
                        taskUpdatedYn = item.getUpdateStatus().getTaskUpdatedYn();
                        potentialUpdatedYn = item.getUpdateStatus().getPotentialUpdatedYn();
                        lastUpdateDate = item.getUpdateStatus().getLastUpdateDate();
                    }
                    // measure 루프에서 수집한 context로 project/initiative/legalEntity enriching
                    String[] ctx = measureContextByTrackingId.getOrDefault(item.getTrackingId(), new String[]{"", "", ""});
                    String project = ctx[0];
                    String initiative = ctx[1];
                    String legalEntity = ctx[2];
                    return ArchivingExcelDataResponse.MonthlySubmissionRow.builder()
                            .measureId(item.getTrackingId())
                            .moduleName(item.getModuleName())
                            .workstreamName(item.getWorkstreamName())
                            .project(project)
                            .initiative(initiative)
                            .measureName(item.getMeasureName())
                            .legalEntity(legalEntity)
                            .departmentName(item.getDepartmentName())
                            .measureOwnerName(item.getMeasureOwnerName())
                            .currentIl(item.getCurrentIl())
                            .ilApprovedDate(item.getIlApprovedDate())
                            .submissionStatus(submissionStatus)
                            .submissionDate(submissionDate)
                            .comment(comment)
                            .taskUpdatedYn(taskUpdatedYn)
                            .potentialUpdatedYn(potentialUpdatedYn)
                            .lastUpdateDate(lastUpdateDate)
                            .approvalInProgress(item.isApprovalInProgress() ? "In Approval" : "-")
                            .build();
                }).collect(java.util.stream.Collectors.toList());

        ArchivingExcelDataResponse response = ArchivingExcelDataResponse.builder()
                .measureTab(measureTab)
                .potentialTabKrw(potentialTabKrw)
                .potentialTabUsd(potentialTabUsd)
                .potentialTabEur(potentialTabEur)
                .taskTab(taskTab)
                .fxTab(fxTab)
                .submissionTab(submissionTab)
                .monthlySubmissionTab(monthlySubmissionTab)
                .build();

        try {
            String json = objectMapper.writeValueAsString(response);
            return json.getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            log.error("Snapshot serialization failed", e);
            return "{}".getBytes(StandardCharsets.UTF_8);
        }
    }

    // ── KRW 원본 매핑 ──────────────────────────────────────────────────────────

    private void mapMonthlyData(Map<String, BigDecimal> map, Integer year, MeasurePotentialDetail d, String suffix) {
        if (year == null) return;
        String s = suffix(suffix);
        BigDecimal jan = krwScale(d.getAmountJan()), feb = krwScale(d.getAmountFeb()), mar = krwScale(d.getAmountMar());
        BigDecimal apr = krwScale(d.getAmountApr()), may = krwScale(d.getAmountMay()), jun = krwScale(d.getAmountJun());
        BigDecimal jul = krwScale(d.getAmountJul()), aug = krwScale(d.getAmountAug()), sep = krwScale(d.getAmountSep());
        BigDecimal oct = krwScale(d.getAmountOct()), nov = krwScale(d.getAmountNov()), dec = krwScale(d.getAmountDec());
        putMonths(map, year, s, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        map.put("Y" + year + s, sumNonNull(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec));
    }

    private void mapMonthlyDataPlan(Map<String, BigDecimal> map, Integer year, MeasurePotentialPlanDetail d, String suffix) {
        if (year == null) return;
        String s = suffix(suffix);
        BigDecimal jan = krwScale(d.getAmountJan()), feb = krwScale(d.getAmountFeb()), mar = krwScale(d.getAmountMar());
        BigDecimal apr = krwScale(d.getAmountApr()), may = krwScale(d.getAmountMay()), jun = krwScale(d.getAmountJun());
        BigDecimal jul = krwScale(d.getAmountJul()), aug = krwScale(d.getAmountAug()), sep = krwScale(d.getAmountSep());
        BigDecimal oct = krwScale(d.getAmountOct()), nov = krwScale(d.getAmountNov()), dec = krwScale(d.getAmountDec());
        putMonths(map, year, s, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        map.put("Y" + year + s, sumNonNull(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec));
    }

    // ── FX 변환 매핑 (KRW 백만원 → K$ / K€, ×1000 스케일링 포함) ──────────────

    private void mapMonthlyDataFx(Map<String, BigDecimal> map, Integer year, MeasurePotentialDetail d, String suffix, ExchangeRateByYearResponse rate) {
        if (year == null) return;
        String s = suffix(suffix);
        BigDecimal jan = fxScale(d.getAmountJan(), rate != null ? rate.getJan() : null);
        BigDecimal feb = fxScale(d.getAmountFeb(), rate != null ? rate.getFeb() : null);
        BigDecimal mar = fxScale(d.getAmountMar(), rate != null ? rate.getMar() : null);
        BigDecimal apr = fxScale(d.getAmountApr(), rate != null ? rate.getApr() : null);
        BigDecimal may = fxScale(d.getAmountMay(), rate != null ? rate.getMay() : null);
        BigDecimal jun = fxScale(d.getAmountJun(), rate != null ? rate.getJun() : null);
        BigDecimal jul = fxScale(d.getAmountJul(), rate != null ? rate.getJul() : null);
        BigDecimal aug = fxScale(d.getAmountAug(), rate != null ? rate.getAug() : null);
        BigDecimal sep = fxScale(d.getAmountSep(), rate != null ? rate.getSep() : null);
        BigDecimal oct = fxScale(d.getAmountOct(), rate != null ? rate.getOct() : null);
        BigDecimal nov = fxScale(d.getAmountNov(), rate != null ? rate.getNov() : null);
        BigDecimal dec = fxScale(d.getAmountDec(), rate != null ? rate.getDec() : null);
        putMonths(map, year, s, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        map.put("Y" + year + s, sumNonNull(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec));
    }

    private void mapMonthlyDataPlanFx(Map<String, BigDecimal> map, Integer year, MeasurePotentialPlanDetail d, String suffix, ExchangeRateByYearResponse rate) {
        if (year == null) return;
        String s = suffix(suffix);
        BigDecimal jan = fxScale(d.getAmountJan(), rate != null ? rate.getJan() : null);
        BigDecimal feb = fxScale(d.getAmountFeb(), rate != null ? rate.getFeb() : null);
        BigDecimal mar = fxScale(d.getAmountMar(), rate != null ? rate.getMar() : null);
        BigDecimal apr = fxScale(d.getAmountApr(), rate != null ? rate.getApr() : null);
        BigDecimal may = fxScale(d.getAmountMay(), rate != null ? rate.getMay() : null);
        BigDecimal jun = fxScale(d.getAmountJun(), rate != null ? rate.getJun() : null);
        BigDecimal jul = fxScale(d.getAmountJul(), rate != null ? rate.getJul() : null);
        BigDecimal aug = fxScale(d.getAmountAug(), rate != null ? rate.getAug() : null);
        BigDecimal sep = fxScale(d.getAmountSep(), rate != null ? rate.getSep() : null);
        BigDecimal oct = fxScale(d.getAmountOct(), rate != null ? rate.getOct() : null);
        BigDecimal nov = fxScale(d.getAmountNov(), rate != null ? rate.getNov() : null);
        BigDecimal dec = fxScale(d.getAmountDec(), rate != null ? rate.getDec() : null);
        putMonths(map, year, s, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        map.put("Y" + year + s, sumNonNull(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec));
    }

    // ── 공통 유틸 ─────────────────────────────────────────────────────────────

    /** DB 원(KRW raw) → 백만원 단위. amount null이면 null 반환. */
    private BigDecimal krwScale(BigDecimal amount) {
        if (amount == null) return null;
        return amount.divide(KRW_DIVISOR, AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    /** DB 원(KRW raw) → 대상통화 K단위: (amount / 1,000,000) × fxRate × 1000. amount null이면 null 반환. */
    private BigDecimal fxScale(BigDecimal amount, BigDecimal fxRate) {
        if (amount == null) return null;
        BigDecimal rate = (fxRate != null) ? fxRate : BigDecimal.ONE;
        return amount.divide(KRW_DIVISOR, 10, RoundingMode.HALF_UP)
                     .multiply(rate).multiply(SCALE_TO_K).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    private void putMonths(Map<String, BigDecimal> map, Integer year, String s,
            BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
            BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
            BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        // 같은 measure에 potential이 여러 개인 경우 null 덮어쓰기 방지 — null은 무시하고 non-null은 합산
        addMonth(map, year + "01" + s, jan); addMonth(map, year + "02" + s, feb); addMonth(map, year + "03" + s, mar);
        addMonth(map, year + "04" + s, apr); addMonth(map, year + "05" + s, may); addMonth(map, year + "06" + s, jun);
        addMonth(map, year + "07" + s, jul); addMonth(map, year + "08" + s, aug); addMonth(map, year + "09" + s, sep);
        addMonth(map, year + "10" + s, oct); addMonth(map, year + "11" + s, nov); addMonth(map, year + "12" + s, dec);
    }

    /** null이면 무시, non-null이면 기존 값에 더함 (같은 row를 여러 potential이 공유할 때 데이터 유실 방지) */
    private void addMonth(Map<String, BigDecimal> map, String key, BigDecimal value) {
        if (value != null) {
            map.merge(key, value, BigDecimal::add);
        }
    }

    private BigDecimal sumNonNull(BigDecimal... vals) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : vals) {
            if (v != null) sum = sum.add(v);
        }
        return sum;
    }

    /** status=Started(00) 이면서 IL >= 2(IL2~IL4)인 경우에만 제출 상태 표시 대상 */
    private boolean isSubmissionEligible(NodeMeasure m) {
        return com.lge.winx.common.enums.ComMeasureStatusCode.START.getCode().equals(m.getMeasureStatusCode())
                && !com.lge.winx.common.enums.MeasureLevelCode.isIl0OrIl1(m.getMeasureLevelCode());
    }

    private String suffix(String s) {
        return (s == null || s.isEmpty()) ? "" : " " + s;
    }

    /** FX 환율 연도별 맵 조회. 조회 실패 시 경고 로그 후 빈 맵 반환. */
    private Map<Integer, ExchangeRateByYearResponse> fetchFxRatesByYear(
            Long nodeBusinessId, int startYear, int endYear, CurrencyCode from, CurrencyCode to) {
        try {
            var response = exchangeRateQueryUseCase.getExchangeRates(
                    ExchangeRateQueryRequest.builder()
                            .nodeBusinessId(nodeBusinessId)
                            .startYear(startYear)
                            .endYear(endYear)
                            .fromCurrency(from)
                            .toCurrency(to)
                            .build());
            return response.getByYear().stream()
                    .collect(Collectors.toMap(ExchangeRateByYearResponse::getYear, r -> r));
        } catch (Exception e) {
            log.warn("FX 환율 조회 실패 - from={}, to={}: {}", from, to, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /** PotentialRow 신규 생성 헬퍼. */
    private ArchivingExcelDataResponse.PotentialRow buildPotentialRow(
            NodeMeasure m, String moduleName, String workstreamName, String projectName, String initiativeName,
            String acc1, String acc2, String inputCurrency, List<String> timelineKeys) {
        return ArchivingExcelDataResponse.PotentialRow.builder()
                .measureId(m.getTrackingId())
                .module(moduleName)
                .workstream(workstreamName)
                .project(projectName)
                .initiative(initiativeName)
                .measureName(m.getName())
                .account1(acc1)
                .account2(acc2)
                .inputCurrency(inputCurrency)
                .monthlyData(initializeTimelineMapWithSuffix(timelineKeys, "(Plan)", "(Act/FC)"))
                .build();
    }

    /** 탭 리스트에서 measureId + account2 로 기존 행 조회, 없으면 신규 생성 후 리스트에 추가. */
    private ArchivingExcelDataResponse.PotentialRow findOrCreatePotentialRow(
            List<ArchivingExcelDataResponse.PotentialRow> tab,
            NodeMeasure m, String moduleName, String workstreamName, String projectName, String initiativeName,
            String acc1, String acc2, String inputCurrency, List<String> timelineKeys) {
        return tab.stream()
                .filter(pr -> pr.getMeasureId().equals(m.getTrackingId()) && pr.getAccount2().equals(acc2))
                .findFirst()
                .orElseGet(() -> {
                    var row = buildPotentialRow(m, moduleName, workstreamName, projectName, initiativeName, acc1, acc2, inputCurrency, timelineKeys);
                    tab.add(row);
                    return row;
                });
    }

    /**
     * Potential 탭은 Plan과 ActFC가 한 행에 섞여 있으므로 모든 키(Plan/ActFC)를 초기화한다.
     */
    private Map<String, BigDecimal> initializeTimelineMapWithSuffix(List<String> keys, String s1, String s2) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (String k : keys) {
            map.put(k + " " + s1, BigDecimal.ZERO);
        }
        for (String k : keys) {
            map.put(k + " " + s2, BigDecimal.ZERO);
        }
        return map;
    }
}
