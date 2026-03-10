package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload 적용 단계 (스펙 3). 검증 통과 건만 DB 반영.
 * <p>순서: Measure(수정/신규) → Task → Potential. 신규 Measure의 mappingCode→trackingId는 반환하여 응답에 반영.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadApplyService {

    // Measure Upload 시트 컬럼명 (스펙 2.1)
    private static final String COL_MAPPING_CODE = "Mapping Code";
    private static final String COL_MEASURE_NAME = "Measure Name";
    private static final String COL_START_YEAR = "Start Year";
    private static final String COL_END_YEAR = "End Year";
    private static final String COL_MEASURE_TYPE = "Measure Type";
    private static final String COL_LEGAL_ENTITY = "Legal Entity";
    private static final String COL_COST_CENTER = "Cost Center";
    private static final String COL_MEASURE_OWNER = "Measure Owner";
    private static final String COL_CURRENCY = "Currency";

    // Task Upload 시트 컬럼명 (스펙 2.x)
    private static final String COL_TASK_TRACKING_ID = "Task trackingId";
    private static final String COL_ACTION = "Action";
    private static final String COL_REMARKS = "Remarks";
    private static final String COL_TASK_STATUS = "Task Status";
    private static final String COL_PLAN_START = "Plan Start";
    private static final String COL_PLAN_END = "Plan End";
    private static final String COL_START = "Start";
    private static final String COL_END = "End";

    // Potential Upload 시트 컬럼명 (스펙 3.x)
    private static final String COL_POTENTIAL_NO = "No";
    private static final String COL_ACCOUNT2 = "Account2";

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final TaskExecutionSaveUseCase taskExecutionSaveUseCase;
    private final PotentialExecutionSaveUseCase potentialExecutionSaveUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /**
     * 검증 결과의 applied 건만 순서대로 적용.
     *
     * @param nodeBusinessId   사업 ID
     * @param map              MapBuilder 결과
     * @param validationResult 검증 결과
     * @return 신규 Measure의 mappingCode→trackingId (응답 applied.items 반영용)
     */
    public MassUploadApplyResult apply(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                       MassUploadValidationResult validationResult) {
        Map<String, String> mappingCodeToTrackingId = new LinkedHashMap<>();
        if (map == null || validationResult == null) {
            return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
        }
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        if (appliedKeys.isEmpty()) {
            return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
        }

        String updId = ContextInfoUtil.getContextMemberNoToString();
        if (updId == null || updId.isBlank()) {
            updId = "mass-upload";
        }

        // lookup / com_code list 한 번에 조회 후 name_en → code 맵으로 보관 (행마다 DB 조회 대신 맵 비교)
        Map<String, String> measureTypeNameEnToCode = buildMeasureTypeNameEnToCodeMap(nodeBusinessId);
        Map<String, String> legalEntityNameEnToCode = comCodeQueryUseCase.getLegalEntityNameEnToCodeMap();
        Map<String, String> costCenterNameEnToCode = comCodeQueryUseCase.getCostCenterNameEnToCodeMap();
        Map<String, String> taskStatusNameEnToCode = comCodeQueryUseCase.getTaskStatusNameEnToCodeMap();
        Map<String, MeasureAccount> accountByNameEn = buildAccountByNameEnMap(nodeBusinessId);

        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            if (!appliedKeys.contains(key)) {
                continue;
            }
            MeasureTaskPotentialDto dto = entry.getValue();
            if (dto.getMeasureRow() == null) {
                continue;
            }

            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                applyMeasureUpdate(nodeBusinessId, trackingId, dto, updId, measureTypeNameEnToCode, legalEntityNameEnToCode, costCenterNameEnToCode);
            } else {
                String newTrackingId = applyMeasureCreate(nodeBusinessId, key, dto, measureTypeNameEnToCode, legalEntityNameEnToCode, costCenterNameEnToCode);
                if (newTrackingId != null && dto.getMeasureRow() != null) {
                    String mappingCode = cell(dto.getMeasureRow(), COL_MAPPING_CODE);
                    if (mappingCode != null && !mappingCode.isBlank()) {
                        mappingCodeToTrackingId.put(mappingCode.trim(), newTrackingId);
                    }
                }
            }

            String effectiveTrackingId = trackingId != null && !trackingId.isBlank()
                    ? trackingId
                    : mappingCodeToTrackingId.get(cell(dto.getMeasureRow(), COL_MAPPING_CODE));
            if (effectiveTrackingId != null) {
                applyTaskRows(nodeBusinessId, effectiveTrackingId, dto, taskStatusNameEnToCode);
                applyPotentialRows(nodeBusinessId, effectiveTrackingId, dto, accountByNameEn);
            }
        }

        return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
    }

    private Set<String> collectAppliedKeys(MassUploadValidationResult validationResult) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            String key = item.getTrackingId() != null && !item.getTrackingId().isBlank()
                    ? item.getTrackingId()
                    : item.getMappingCode();
            if (key != null && !key.isBlank()) {
                keys.add(key);
            }
        }
        return keys;
    }

    private String resolveTrackingIdForKey(String key, MassUploadValidationResult validationResult) {
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            String k = item.getTrackingId() != null && !item.getTrackingId().isBlank()
                    ? item.getTrackingId()
                    : item.getMappingCode();
            if (key.equals(k)) {
                return item.getTrackingId();
            }
        }
        return null;
    }

    private void applyMeasureUpdate(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto, String updId,
                                    Map<String, String> measureTypeNameEnToCode, Map<String, String> legalEntityNameEnToCode, Map<String, String> costCenterNameEnToCode) {
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        NodeMeasure measure = measureOpt.get();
        MeasureUploadRowDto row = dto.getMeasureRow();
        Integer startYear = parseYear(cell(row, COL_START_YEAR));
        Integer endYear = parseYear(cell(row, COL_END_YEAR));
        String name = cell(row, COL_MEASURE_NAME);
        String measureTypeCode = resolveCodeFromMap(cell(row, COL_MEASURE_TYPE), measureTypeNameEnToCode);
        String legalEntityCode = resolveCodeFromMap(cell(row, COL_LEGAL_ENTITY), legalEntityNameEnToCode);
        String costCenterCode = resolveCodeFromMap(cell(row, COL_COST_CENTER), costCenterNameEnToCode);
        Long measureOwnerId = parseLong(cell(row, COL_MEASURE_OWNER));
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(cell(row, COL_CURRENCY));

        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(name != null && !name.isBlank() ? name : measure.getName());
        command.setLegalEntityCode(legalEntityCode != null ? legalEntityCode : measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(costCenterCode != null ? costCenterCode : measure.getMeasureCostCenterCode());
        command.setMeasureOwnerId(measureOwnerId != null ? measureOwnerId : measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(startYear != null ? startYear : measure.getStartYear());
        command.setEndYear(endYear != null ? endYear : measure.getEndYear());
        command.setMeasureTypeCode(measureTypeCode != null ? measureTypeCode : measure.getMeasureTypeCode());
        command.setCurrencyCode(currencyCode != null ? currencyCode : measure.getCurrencyCode());

        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);
        log.debug("Mass upload measure updated: trackingId={}", trackingId);
    }

    private String applyMeasureCreate(Long nodeBusinessId, String key, MeasureTaskPotentialDto dto,
                                      Map<String, String> measureTypeNameEnToCode, Map<String, String> legalEntityNameEnToCode, Map<String, String> costCenterNameEnToCode) {
        MeasureUploadRowDto row = dto.getMeasureRow();
        String name = cell(row, COL_MEASURE_NAME);
        if (name == null || name.isBlank()) {
            log.warn("Mass upload measure create skipped: Measure Name empty for key={}", key);
            return null;
        }
        Long measureOwnerId = parseLong(cell(row, COL_MEASURE_OWNER));
        if (measureOwnerId == null) {
            log.warn("Mass upload measure create skipped: Measure Owner empty or invalid for key={}", key);
            return null;
        }

        InitiativeContextDto tempContext = tempInitiativeContextQueryUseCase.getTempContext(nodeBusinessId);
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(name.trim());
        request.setBusinessId(nodeBusinessId);
        request.setMeasureOwnerId(measureOwnerId);
        request.setInitiativeId(tempContext.getInitiativeId());
        request.setDescription(cell(row, "Description"));
        request.setCurrency(MassUploadCurrencyResolver.toCurrencyCode(cell(row, COL_CURRENCY)));

        Long nodeMeasureId = nodeMeasureCommandUseCase.create(request);
        Optional<NodeMeasure> created = nodeMeasureQueryPort.findById(nodeMeasureId);
        if (created.isEmpty()) {
            return null;
        }
        String newTrackingId = created.get().getTrackingId();
        log.debug("Mass upload measure created: mappingCode={}, trackingId={}", key, newTrackingId);
        return newTrackingId;
    }

    private void applyTaskRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto, Map<String, String> taskStatusNameEnToCode) {
        if (dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        Long nodeMeasureId = measureOpt.get().getId();
        List<SaveTaskExecutionItemRequest> items = new ArrayList<>();
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            Integer taskTrackingId = parseInteger(cellTask(row, COL_TASK_TRACKING_ID));
            if (taskTrackingId == null) {
                continue;
            }
            Optional<MeasureTask> existing = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, taskTrackingId);
            SaveTaskExecutionItemRequest item = new SaveTaskExecutionItemRequest();
            item.setId(existing.map(MeasureTask::getId).orElse(null));
            item.setAction(cellTask(row, COL_ACTION));
            item.setRemarks(cellTask(row, COL_REMARKS));
            item.setTaskStatusCode(resolveCodeFromMap(cellTask(row, COL_TASK_STATUS), taskStatusNameEnToCode));
            item.setActFcStartDate(parseLocalDate(cellTask(row, COL_START)));
            item.setActFcEndDate(parseLocalDate(cellTask(row, COL_END)));
            if (item.getActFcStartDate() == null) {
                item.setActFcStartDate(parseLocalDate(cellTask(row, COL_PLAN_START)));
            }
            if (item.getActFcEndDate() == null) {
                item.setActFcEndDate(parseLocalDate(cellTask(row, COL_PLAN_END)));
            }
            items.add(item);
        }
        if (items.isEmpty()) {
            return;
        }
        SaveTaskExecutionRequest request = new SaveTaskExecutionRequest();
        request.setNodeMeasureId(nodeMeasureId);
        request.setTasks(items);
        taskExecutionSaveUseCase.saveTasks(request);
        log.debug("Mass upload tasks saved: trackingId={}, count={}", trackingId, items.size());
    }

    private void applyPotentialRows(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto, Map<String, MeasureAccount> accountByNameEn) {
        if (dto.getPotentialRows() == null || dto.getPotentialRows().isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        NodeMeasure measure = measureOpt.get();
        Long nodeMeasureId = measure.getId();
        Integer startYear = measure.getStartYear();
        Integer endYear = measure.getEndYear();
        if (startYear == null || endYear == null) {
            return;
        }

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            Integer no = parseInteger(cellPotential(row, COL_POTENTIAL_NO));
            if (no == null) {
                continue;
            }
            String account2 = cellPotential(row, COL_ACCOUNT2);
            MeasureAccount account = account2 != null && !account2.isBlank()
                    ? accountByNameEn.get(account2.trim().toLowerCase())
                    : null;
            String accountCode = account != null ? account.getCode() : null;
            String accountName = account != null ? account.getName() : (account2 != null ? account2 : null);
            if (accountCode == null) {
                continue;
            }

            Optional<MeasurePotential> potentialOpt = measurePotentialQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, no);
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                // totalAmount: 연도 컬럼("2024")이 있으면 사용, 없으면 해당 연도 월별 컬럼(202601 (Plan), 202602 (Act/FC) 등) 합산
                BigDecimal totalAmount = row.getCells() != null
                        ? sumYearAmountFromCells(row.getCells(), year)
                        : BigDecimal.ZERO;
                if (totalAmount == null) {
                    totalAmount = BigDecimal.ZERO;
                }
                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                if (potentialOpt.isPresent()) {
                    item.setId(potentialOpt.get().getId());
                    existingDetails.stream()
                            .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                            .findFirst()
                            .ifPresent(d -> item.setDetailId(d.getId()));
                } else {
                    item.setId(null);
                }
                item.setAmountJan(null);
                item.setAmountFeb(null);
                item.setAmountMar(null);
                item.setAmountApr(null);
                item.setAmountMay(null);
                item.setAmountJun(null);
                item.setAmountJul(null);
                item.setAmountAug(null);
                item.setAmountSep(null);
                item.setAmountOct(null);
                item.setAmountNov(null);
                item.setAmountDec(null);

                SavePotentialExecutionRequest req = new SavePotentialExecutionRequest();
                req.setNodeMeasureId(nodeMeasureId);
                req.setPotentials(List.of(item));
                potentialExecutionSaveUseCase.savePotentials(req);
                if (potentialOpt.isEmpty()) {
                    Optional<MeasurePotential> created = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                            .filter(p -> accountCode.equals(p.getMeasureAccountCode()))
                            .filter(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()).stream()
                                    .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                            .findFirst();
                    if (created.isPresent()) {
                        potentialOpt = created;
                        existingDetails = measurePotentialDetailQueryPort.findByMeasurePotentialId(created.get().getId());
                    }
                }
            }
        }
        log.debug("Mass upload potentials saved: trackingId={}, rowCount={}", trackingId, dto.getPotentialRows().size());
    }

    /** list 한 번 조회 후 만든 name_en → code 맵에서 엑셀 영문 셀값으로 code 반환 (대소문자 무시). */
    private static String resolveCodeFromMap(String cellValue, Map<String, String> nameEnToCode) {
        if (cellValue == null || cellValue.isBlank() || nameEnToCode == null) {
            return null;
        }
        return nameEnToCode.get(cellValue.trim().toLowerCase());
    }

    /** Measure Type list 한 번 조회 후 name_en → code 맵 생성. */
    private Map<String, String> buildMeasureTypeNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureType> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureType(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureType();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureType e : list) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    /** Measure Account list 한 번 조회 후 name_en → entity 맵 생성 (Potential Account2 매칭용). */
    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        return list.stream()
                .filter(e -> e.getNameEn() != null && !e.getNameEn().isBlank())
                .collect(Collectors.toMap(e -> e.getNameEn().trim().toLowerCase(), e -> e, (a, b) -> a, LinkedHashMap::new));
    }

    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** 연도 파싱. "2026" 또는 "Y2026" 형식 지원 (Y 접두어 제거 후 뒤 4자리 사용) */
    private static Integer parseYear(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim();
        if (v.length() >= 4 && (v.charAt(0) == 'Y' || v.charAt(0) == 'y')) {
            v = v.substring(1).trim();
        }
        if (v.length() != 4) {
            return null;
        }
        try {
            int y = Integer.parseInt(v);
            return (y >= 1900 && y <= 2100) ? y : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInteger(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long parseLong(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate parseLocalDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static BigDecimal parseBigDecimal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 해당 연도 금액 계산: 연도 단일 컬럼("2024")이 있으면 그 값을 쓰고, 없으면 해당 연도 월별 컬럼(202601 (Plan), 202602 (Act/FC) 등) 값을 합산.
     */
    private static BigDecimal sumYearAmountFromCells(Map<String, String> cells, int year) {
        if (cells == null || cells.isEmpty()) {
            return null;
        }
        String yearStr = String.valueOf(year);
        String direct = MassUploadCellUtil.getCellValueByHeader(cells, yearStr);
        if (direct != null && !direct.isBlank()) {
            BigDecimal v = parseBigDecimal(direct);
            return v != null ? v : BigDecimal.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (key.length() >= 6 && key.substring(0, 6).matches("\\d{6}")) {
                int y = Integer.parseInt(key.substring(0, 4));
                if (y == year) {
                    BigDecimal v = parseBigDecimal(e.getValue());
                    if (v != null) {
                        sum = sum.add(v);
                    }
                }
            }
        }
        return sum;
    }
}
