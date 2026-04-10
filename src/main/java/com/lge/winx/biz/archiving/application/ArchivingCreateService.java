package com.lge.winx.biz.archiving.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.attachment.application.dto.GeneratedFileCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.archiving.api.dto.ArchivingCreateResponse;
import com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse;
import com.lge.winx.biz.archiving.api.dto.CreateArchivingRequest;
import com.lge.winx.biz.archiving.application.port.ArchivingCreateUseCase;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.repository.*;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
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
    private final ObjectMapper objectMapper;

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
        List<ArchivingExcelDataResponse.PotentialRow> potentialTab = new ArrayList<>();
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

        java.util.Set<String> excludedFromSumCodes = MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES;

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
        // 코드-이름 매핑용 캐시 (성능 최적화)
        String lang = "en"; // 기본 언어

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
        
        Map<String, String> ccMap = new HashMap<>();
        comCodeQueryUseCase.getCostCenter(lang).forEach(c -> ccMap.put(c.getCode(), c.getName()));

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

            // 1. Financial Data Aggregation (OI calculation)
            Map<String, BigDecimal> measureMonthlyPlanSum = initializeTimelineMap(timelineKeys); // Plan 합계 (AC0052 제외)
            Map<String, BigDecimal> measureMonthlyActSum = initializeTimelineMap(timelineKeys);  // Act/FC 합계 (AC0052 제외)

            // 1-1. Plan Data (measure_potential_plan_detail)
            List<MeasurePotentialPlan> plans = measurePotentialPlanRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            for (MeasurePotentialPlan p : plans) {
                List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailRepository.findByMeasurePotentialPlanId(p.getId());
                
                // Account Hierarchy Mapping
                String acc1 = "";
                String acc2 = "";
                var acc = accountMap.get(p.getMeasureAccountCode());
                if (acc != null) {
                    if (acc.getParentCode() != null) {
                        var parentAcc = accountMap.get(acc.getParentCode());
                        acc1 = (parentAcc != null) ? parentAcc.getName() : "";
                        acc2 = acc.getName();
                    } else {
                        acc1 = acc.getName();
                        acc2 = "-";
                    }
                }

                // Potential 탭용 데이터 (Plan 정보 먼저 담기)
                ArchivingExcelDataResponse.PotentialRow pRow = ArchivingExcelDataResponse.PotentialRow.builder()
                        .measureId(m.getTrackingId())
                        .module(moduleName)
                        .workstream(workstreamName)
                        .project(projectName)
                        .initiative(initiativeName)
                        .measureName(m.getName())
                        .account1(acc1)
                        .account2(acc2)
                        .inputCurrency(m.getCurrencyCode() + " (백만원)")
                        .monthlyData(initializeTimelineMapWithSuffix(timelineKeys, "(Plan)", "(Act/FC)"))
                        .build();

                for (MeasurePotentialPlanDetail d : details) {
                    mapMonthlyDataPlan(pRow.getMonthlyData(), d.getYear(), d, "(Plan)");
                    if (!excludedFromSumCodes.contains(p.getMeasureAccountCode())) {
                        addMonthlyDataPlan(measureMonthlyPlanSum, d.getYear(), d);
                    }
                }
                potentialTab.add(pRow);
            }

            // 1-2. Act/FC Data (measure_potential_detail)
            List<MeasurePotential> potentials = measurePotentialRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            for (MeasurePotential p : potentials) {
                List<MeasurePotentialDetail> details = measurePotentialDetailRepository.findByMeasurePotentialId(p.getId());
                
                // Account Hierarchy Mapping for Matching
                String acc1 = "";
                String acc2 = "";
                var acc = accountMap.get(p.getMeasureAccountCode());
                if (acc != null) {
                    if (acc.getParentCode() != null) {
                        var parentAcc = accountMap.get(acc.getParentCode());
                        acc1 = (parentAcc != null) ? parentAcc.getName() : "";
                        acc2 = acc.getName();
                    } else {
                        acc1 = acc.getName();
                        acc2 = "-";
                    }
                }

                // 기존에 매칭되는 PotentialRow가 있다면 거기에 Act/FC 정보를 채움 (account2 기준)
                String finalAcc2 = acc2;
                ArchivingExcelDataResponse.PotentialRow pRow = potentialTab.stream()
                        .filter(pr -> pr.getMeasureId().equals(m.getTrackingId()) && pr.getAccount2().equals(finalAcc2))
                        .findFirst()
                        .orElse(null);

                if (pRow == null) {
                    pRow = ArchivingExcelDataResponse.PotentialRow.builder()
                            .measureId(m.getTrackingId())
                            .module(moduleName)
                            .workstream(workstreamName)
                            .project(projectName)
                            .initiative(initiativeName)
                            .measureName(m.getName())
                            .account1(acc1)
                            .account2(acc2)
                            .inputCurrency(m.getCurrencyCode() + " (백만원)")
                            .monthlyData(initializeTimelineMapWithSuffix(timelineKeys, "(Plan)", "(Act/FC)"))
                            .build();
                    potentialTab.add(pRow);
                }

                for (MeasurePotentialDetail d : details) {
                    mapMonthlyData(pRow.getMonthlyData(), d.getYear(), d, "(Act/FC)");
                    if (!excludedFromSumCodes.contains(p.getMeasureAccountCode())) {
                        addMonthlyData(measureMonthlyActSum, d.getYear(), d);
                    }
                }
            }

            // 2. Task 정보 수집
            List<MeasureTask> tasks = measureTaskRepository.findByNodeMeasureIdAndIsActiveTrue(m.getId());
            LocalDate earliestPlanStart = null;
            LocalDate latestPlanEnd = null;
            LocalDate earliestActStart = null;
            LocalDate latestActEnd = null;
            StringBuilder actionPlans = new StringBuilder();
            StringBuilder remarkPlans = new StringBuilder();

            for (MeasureTask t : tasks) {
                ArchivingExcelDataResponse.TaskRow tRow = ArchivingExcelDataResponse.TaskRow.builder()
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
                        .build();
                taskTab.add(tRow);

                if (earliestPlanStart == null || (t.getPlanStartDate() != null && t.getPlanStartDate().isBefore(earliestPlanStart))) earliestPlanStart = t.getPlanStartDate();
                if (latestPlanEnd == null || (t.getPlanEndDate() != null && t.getPlanEndDate().isAfter(latestPlanEnd))) latestPlanEnd = t.getPlanEndDate();
                if (earliestActStart == null || (t.getStartDate() != null && t.getStartDate().isBefore(earliestActStart))) earliestActStart = t.getStartDate();
                if (latestActEnd == null || (t.getEndDate() != null && t.getEndDate().isAfter(latestActEnd))) latestActEnd = t.getEndDate();
                if (t.getAction() != null) actionPlans.append(t.getAction()).append("\n");
                if (t.getRemarks() != null) remarkPlans.append(t.getRemarks()).append("\n");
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
                        .submissionStatus("제출완료")
                        .submissionDate(sub.get().getRegDtm())
                        .comment(sub.get().getComment())
                        .task(tasks.size())
                        .potential(potentials.size())
                        .lastUpdateDate(m.getUpdDtm())
                        .build());
            }

            // 4. Measure 탭용 요약 행 추가 (Operation Income 대응)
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
                    .signal1("") // Signal 필드 필요 시 로직 추가
                    .signal2("")
                    .moduleLeader(userNameMap.getOrDefault(m.getModuleLeaderId(), ""))
                    .controller(userNameMap.getOrDefault(m.getModuleControllerId(), ""))
                    .implementationLevel(com.lge.winx.common.enums.MeasureLevelCode.fromCode(m.getMeasureLevelCode()).getGateLevelName())
                    .status(com.lge.winx.common.enums.ComMeasureStatusCode.fromCode(m.getMeasureStatusCode()).getName())
                    .creationDate(m.getRegDtm())
                    .lastUpdateDate(m.getUpdDtm())
                    .submissionStatus(sub.isPresent() ? "제출완료" : "")
                    .submissionDate(sub.isPresent() ? sub.get().getRegDtm() : null)
                    .ohAccount(ohAcc != null ? ohAcc.getName() : m.getMeasureAccountCode())
                    .monthlyPlan(measureMonthlyPlanSum)
                    .monthlyActFc(measureMonthlyActSum)
                    .build());
        }

        ArchivingExcelDataResponse response = ArchivingExcelDataResponse.builder()
                .measureTab(measureTab)
                .potentialTab(potentialTab)
                .taskTab(taskTab)
                .submissionTab(submissionTab)
                .build();

        try {
            String json = objectMapper.writeValueAsString(response);
            return json.getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            log.error("Snapshot serialization failed", e);
            return "{}".getBytes(StandardCharsets.UTF_8);
        }
    }

    private void mapMonthlyData(Map<String, BigDecimal> map, Integer year, MeasurePotentialDetail d, String suffix) {
        if (year == null) return;
        String s = (suffix == null || suffix.isEmpty()) ? "" : " " + suffix;
        map.put("Y" + year + s, d.getTotalAmount());
        map.put(year + "01" + s, d.getAmountJan());
        map.put(year + "02" + s, d.getAmountFeb());
        map.put(year + "03" + s, d.getAmountMar());
        map.put(year + "04" + s, d.getAmountApr());
        map.put(year + "05" + s, d.getAmountMay());
        map.put(year + "06" + s, d.getAmountJun());
        map.put(year + "07" + s, d.getAmountJul());
        map.put(year + "08" + s, d.getAmountAug());
        map.put(year + "09" + s, d.getAmountSep());
        map.put(year + "10" + s, d.getAmountOct());
        map.put(year + "11" + s, d.getAmountNov());
        map.put(year + "12" + s, d.getAmountDec());
    }

    private void mapMonthlyDataPlan(Map<String, BigDecimal> map, Integer year, MeasurePotentialPlanDetail d, String suffix) {
        if (year == null) return;
        String s = (suffix == null || suffix.isEmpty()) ? "" : " " + suffix;
        map.put("Y" + year + s, d.getTotalAmount());
        map.put(year + "01" + s, d.getAmountJan());
        map.put(year + "02" + s, d.getAmountFeb());
        map.put(year + "03" + s, d.getAmountMar());
        map.put(year + "04" + s, d.getAmountApr());
        map.put(year + "05" + s, d.getAmountMay());
        map.put(year + "06" + s, d.getAmountJun());
        map.put(year + "07" + s, d.getAmountJul());
        map.put(year + "08" + s, d.getAmountAug());
        map.put(year + "09" + s, d.getAmountSep());
        map.put(year + "10" + s, d.getAmountOct());
        map.put(year + "11" + s, d.getAmountNov());
        map.put(year + "12" + s, d.getAmountDec());
    }

    private void addMonthlyData(Map<String, BigDecimal> map, Integer year, MeasurePotentialDetail d) {
        if (year == null) return;
        addToMap(map, "Y" + year, d.getTotalAmount());
        addToMap(map, year + "01", d.getAmountJan());
        addToMap(map, year + "02", d.getAmountFeb());
        addToMap(map, year + "03", d.getAmountMar());
        addToMap(map, year + "04", d.getAmountApr());
        addToMap(map, year + "05", d.getAmountMay());
        addToMap(map, year + "06", d.getAmountJun());
        addToMap(map, year + "07", d.getAmountJul());
        addToMap(map, year + "08", d.getAmountAug());
        addToMap(map, year + "09", d.getAmountSep());
        addToMap(map, year + "10", d.getAmountOct());
        addToMap(map, year + "11", d.getAmountNov());
        addToMap(map, year + "12", d.getAmountDec());
    }

    private void addMonthlyDataPlan(Map<String, BigDecimal> map, Integer year, MeasurePotentialPlanDetail d) {
        if (year == null) return;
        addToMap(map, "Y" + year, d.getTotalAmount());
        addToMap(map, year + "01", d.getAmountJan());
        addToMap(map, year + "02", d.getAmountFeb());
        addToMap(map, year + "03", d.getAmountMar());
        addToMap(map, year + "04", d.getAmountApr());
        addToMap(map, year + "05", d.getAmountMay());
        addToMap(map, year + "06", d.getAmountJun());
        addToMap(map, year + "07", d.getAmountJul());
        addToMap(map, year + "08", d.getAmountAug());
        addToMap(map, year + "09", d.getAmountSep());
        addToMap(map, year + "10", d.getAmountOct());
        addToMap(map, year + "11", d.getAmountNov());
        addToMap(map, year + "12", d.getAmountDec());
    }

    private void addToMap(Map<String, BigDecimal> map, String key, BigDecimal value) {
        if (value == null) return;
        map.put(key, map.getOrDefault(key, BigDecimal.ZERO).add(value));
    }

    /**
     * 타임라인 맵을 0으로 초기화하여 모든 행이 동일한 키를 갖도록 보장한다. (엑셀 컬럼 생성용)
     */
    private Map<String, BigDecimal> initializeTimelineMap(List<String> keys) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (String k : keys) {
            map.put(k, BigDecimal.ZERO);
        }
        return map;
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
