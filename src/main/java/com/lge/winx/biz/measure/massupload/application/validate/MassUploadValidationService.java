package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload 검증 서비스.
 * <p>파싱·Map 구성 결과를 받아 Measure/Task/Potential 행별로 검증한 뒤, 적용 가능 건(applied)과
 * 불가 건(notApplied)을 구분해 반환한다. DB에는 쓰지 않으며, 통과한 건만 이후 Apply 단계에서 반영된다.</p>
 *
 * <p>검증 순서:</p>
 * <ol>
 *   <li>Measure 시트: Measure ID·Mapping Code 중복, Task/Potential 시트 내 키 중복</li>
 *   <li>Potential: 연도가 Measure 기간 밖인지</li>
 *   <li>키별: Measure 존재·사업 소속, 신규 행 Mapping Code 필수, OH Account 유효, Module 존재·staffing 완료</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class MassUploadValidationService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final NodeTreeQueryPort nodeTreeQueryPort;

    /**
     * 파싱·Map 구성 결과를 검증하여 적용 가능/불가 목록을 반환한다.
     *
     * @param nodeBusinessId 사업 ID (Measure 소속·Module·OH Account 조회에 사용)
     * @param map            MapBuilder 결과. 키=Measure ID 또는 Mapping code, 값=해당 Measure 행 + Task/Potential 행 목록
     * @param parseResult    파싱 결과 (중복 검사는 시트 원본 행 번호 기준)
     * @return appliedItems(적용 대상), notAppliedItems(오류·제외 대상). 스펙 6.1 응답 생성에 사용
     */
    public MassUploadValidationResult validate(Long nodeBusinessId,
                                                Map<String, MeasureTaskPotentialDto> map,
                                                MassUploadParseResult parseResult) {
        List<MassUploadAppliedItemDto> appliedItems = new ArrayList<>();
        List<MassUploadNotAppliedItemDto> notAppliedItems = new ArrayList<>();

        if (map == null || map.isEmpty()) {
            return MassUploadValidationResult.builder()
                    .appliedItems(appliedItems)
                    .notAppliedItems(notAppliedItems)
                    .build();
        }

        // OH Account 검증용: account level 2 중 AC0052 제외한 코드 Set + nameEn→code Map
        Set<String> ohAccountValidCodes = buildOhAccountValidCodes(nodeBusinessId);
        Map<String, String> ohAccountNameEnToCode = buildOhAccountNameEnToCodeMap(nodeBusinessId);

        // Module 검증용: 사업별 활성·비tmp 모듈 목록 → 이름(trim 소문자) → NodeModule
        Map<String, NodeModule> moduleByName = buildModuleByNameMap(nodeBusinessId);

        // ----- 1) Measure 시트: Measure ID·Mapping Code 중복 수집 (스펙 1-1, 1-2) -----
        List<MeasureUploadRowDto> measureRows = parseResult.getMeasureRows() != null ? parseResult.getMeasureRows() : List.of();

        Map<String, List<Integer>> measureIdToRows = new LinkedHashMap<>();
        Map<String, List<Integer>> mappingCodeToRows = new LinkedHashMap<>();
        for (MeasureUploadRowDto row : measureRows) {
            String mid = cell(row, MassUploadHeader.MEASURE_ID);
            String mcode = cell(row, MassUploadHeader.MAPPING_CODE);
            if (mid != null && !mid.isBlank()) {
                measureIdToRows.computeIfAbsent(mid.trim(), k -> new ArrayList<>()).add(row.getRowNumber());
            }
            if (mcode != null && !mcode.isBlank()) {
                mappingCodeToRows.computeIfAbsent(mcode.trim(), k -> new ArrayList<>()).add(row.getRowNumber());
            }
        }

        // 동일 Measure ID 2행 이상 → 해당 행 전부 notApplied (스펙 1-1). 해당 ID는 applied 대상에서 제외.
        Set<String> duplicateMeasureIds = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : measureIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicateMeasureIds.add(e.getKey());
                MassUploadErrorCode err = MassUploadErrorCode.MEASURE_ID_DUPLICATE_IN_SHEET;
                for (Integer rowNum : e.getValue()) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, err, e.getKey()));
                }
            }
        }

        // 동일 mappingCode 2행 이상 → 두 번째 이후 행만 notApplied (스펙 1-2, 첫 번째 행은 applied 가능)
        for (Map.Entry<String, List<Integer>> e : mappingCodeToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                MassUploadErrorCode err = MassUploadErrorCode.MAPPING_CODE_DUPLICATE_IN_SHEET;
                for (int i = 1; i < e.getValue().size(); i++) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, e.getValue().get(i), MassUploadHeader.MAPPING_CODE, err, e.getKey()));
                }
            }
        }

        // ----- 1b) Task 시트: 동일 Measure + 동일 Task trackingId 중복 수집 (스펙 2-4) -----
        Map<String, List<Integer>> taskKeyIdToRows = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (TaskUploadRowDto row : entry.getValue().getTaskRows()) {
                String taskId = cellTask(row, MassUploadHeader.TASK_TRACKING_ID);
                if (taskId == null || taskId.isBlank()) {
                    continue;
                }
                String composite = key + "|" + taskId.trim();
                taskKeyIdToRows.computeIfAbsent(composite, k -> new ArrayList<>()).add(row.getRowNumber());
            }
        }
        Set<String> taskDuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : taskKeyIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                String keyPart = e.getKey().substring(0, e.getKey().indexOf('|'));
                String taskIdPart = e.getKey().substring(e.getKey().indexOf('|') + 1);
                for (Integer rowNum : e.getValue()) {
                    taskDuplicateKeyRows.add(keyPart + "|" + rowNum);
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, rowNum, MassUploadHeader.TASK_TRACKING_ID, MassUploadErrorCode.TASK_TRACKING_ID_DUPLICATE_IN_SHEET, taskIdPart));
                }
            }
        }

        // 1c) Potential: 같은 Measure + 같은 No 2행 이상 → 해당 행 전부 notApplied (스펙 3-4). No 비어 있음 (3-13). 연도 기간 밖 (3-5a).
        Map<String, List<Integer>> potentialKeyNoToRows = new LinkedHashMap<>();
        Set<String> potentialNoEmptyKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                String no = cellPotential(row, MassUploadHeader.POTENTIAL_NO);
                if (no == null || no.isBlank()) {
                    potentialNoEmptyKeyRows.add(key + "|" + row.getRowNumber());
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), MassUploadHeader.POTENTIAL_NO, MassUploadErrorCode.POTENTIAL_NO_REQUIRED, null));
                } else {
                    String composite = key + "|" + no.trim();
                    potentialKeyNoToRows.computeIfAbsent(composite, k -> new ArrayList<>()).add(row.getRowNumber());
                }
            }
        }
        Set<String> potentialDuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : potentialKeyNoToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                String keyPart = e.getKey().substring(0, e.getKey().indexOf('|'));
                String noPart = e.getKey().substring(e.getKey().indexOf('|') + 1);
                for (Integer rowNum : e.getValue()) {
                    potentialDuplicateKeyRows.add(keyPart + "|" + rowNum);
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, rowNum, MassUploadHeader.POTENTIAL_NO, MassUploadErrorCode.POTENTIAL_NO_DUPLICATE_IN_SHEET, noPart));
                }
            }
        }

        // ----- Potential 연도 검사용: 키별 Measure 기간(Start Year ~ End Year) 수집 -----
        // 기존 Measure는 DB 기준, 신규는 Measure 시트 셀(Start Year, End Year) 기준 (스펙 3-5a)
        Map<String, int[]> keyToYearRange = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureUploadRowDto measureRow = entry.getValue().getMeasureRow();
            if (measureRow == null) {
                continue;
            }
            String measureId = cell(measureRow, MassUploadHeader.MEASURE_ID);
            if (measureId != null && !measureId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isPresent() && nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    NodeMeasure m = measureOpt.get();
                    if (m.getStartYear() != null && m.getEndYear() != null) {
                        keyToYearRange.put(key, new int[]{m.getStartYear(), m.getEndYear()});
                    }
                }
            } else {
                Integer startY = parseYear(cell(measureRow, MassUploadHeader.START_YEAR));
                Integer endY = parseYear(cell(measureRow, MassUploadHeader.END_YEAR));
                if (startY != null && endY != null) {
                    keyToYearRange.put(key, new int[]{startY, endY});
                }
            }
        }
        Set<String> potentialYearOutKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            int[] range = keyToYearRange.get(key);
            if (range == null) {
                continue;
            }
            int startYear = range[0];
            int endYear = range[1];
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                if (potentialNoEmptyKeyRows.contains(key + "|" + row.getRowNumber()) || potentialDuplicateKeyRows.contains(key + "|" + row.getRowNumber())) {
                    continue;
                }
                if (row.getCells() == null) {
                    continue;
                }
                for (String colName : row.getCells().keySet()) {
                    Integer year = parseYear(colName);
                    if (year == null) {
                        continue;
                    }
                    if (year < startYear || year > endYear) {
                        String val = row.getCells().get(colName);
                        if (val != null && !val.isBlank() && !val.trim().equals("0")) {
                            potentialYearOutKeyRows.add(key + "|" + row.getRowNumber());
                            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), colName, MassUploadErrorCode.POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD, val));
                            break;
                        }
                    }
                }
            }
        }

        // ----- 2) 키별 검증: Measure 존재·소속, OH Account, Module, applied/notApplied 판단 -----
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureTaskPotentialDto dto = entry.getValue();
            MeasureUploadRowDto measureRow = dto.getMeasureRow();

            if (measureRow == null) {
                // Measure Upload 시트에 없는 키 (Task/Potential 시트에만 있음) → MEASURE_NOT_RESOLVED
                addNotAppliedForTaskPotentialRows(dto, notAppliedItems);
                continue;
            }

            int rowNum = measureRow.getRowNumber();
            String measureId = cell(measureRow, MassUploadHeader.MEASURE_ID);
            String mappingCode = cell(measureRow, MassUploadHeader.MAPPING_CODE);
            boolean hasMeasureId = measureId != null && !measureId.isBlank();
            boolean hasMappingCode = mappingCode != null && !mappingCode.isBlank();

            // 동일 Measure ID가 2행 이상이면 전부 notApplied 처리했으므로 해당 키는 applied 제외
            if (hasMeasureId && duplicateMeasureIds.contains(measureId.trim())) {
                continue;
            }
            if (notAppliedItems.stream().anyMatch(n -> MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(n.getSheet()) && rowNum == n.getRow())) {
                continue;
            }

            if (hasMeasureId) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isEmpty()) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_NOT_FOUND, measureId));
                    continue;
                }
                if (!nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_BUSINESS_MISMATCH, measureId));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems)) {
                    continue;
                }
                if (!isModuleValid(measureRow, rowNum, moduleByName, notAppliedItems)) {
                    continue;
                }
                appliedItems.add(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(hasMappingCode ? mappingCode.trim() : null)
                        .trackingId(measureId.trim())
                        .build());
                addAppliedForTaskPotentialRows(dto, key, measureId.trim(), appliedItems, taskDuplicateKeyRows, potentialDuplicateKeyRows, potentialNoEmptyKeyRows, potentialYearOutKeyRows);
            } else {
                // 신규 행: mappingCode 필수 (스펙 1-3)
                if (!hasMappingCode) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MAPPING_CODE, MassUploadErrorCode.MAPPING_CODE_REQUIRED_FOR_NEW_ROW, null));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems)) {
                    continue;
                }
                if (!isModuleValid(measureRow, rowNum, moduleByName, notAppliedItems)) {
                    continue;
                }
                appliedItems.add(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(mappingCode.trim())
                        .trackingId(null)
                        .build());
                addAppliedForTaskPotentialRows(dto, key, null, appliedItems, taskDuplicateKeyRows, potentialDuplicateKeyRows, potentialNoEmptyKeyRows, potentialYearOutKeyRows);
            }
        }

        // Task/Potential 전용: Measure 시트에 없고 시트에만 있는 키에 대한 notApplied는 위에서 addNotAppliedForTaskPotentialRows 로 처리됨.
        return MassUploadValidationResult.builder()
                .appliedItems(appliedItems)
                .notAppliedItems(notAppliedItems)
                .build();
    }

    /** Measure 검증 통과 시 해당 키의 Task/Potential 행 중 중복·No비어있음·연도기간 실패 제외하고 applied에 추가 (스펙 2-4, 3-4, 3-13, 3-5a) */
    private void addAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, String key, String trackingId,
                                                List<MassUploadAppliedItemDto> appliedItems,
                                                Set<String> taskDuplicateKeyRows, Set<String> potentialDuplicateKeyRows,
                                                Set<String> potentialNoEmptyKeyRows, Set<String> potentialYearOutKeyRows) {
        String tid = trackingId;
        for (var row : dto.getTaskRows()) {
            if (taskDuplicateKeyRows.contains(key + "|" + row.getRowNumber())) {
                continue;
            }
            appliedItems.add(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_TASK_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
        for (var row : dto.getPotentialRows()) {
            String keyRow = key + "|" + row.getRowNumber();
            if (potentialDuplicateKeyRows.contains(keyRow) || potentialNoEmptyKeyRows.contains(keyRow) || potentialYearOutKeyRows.contains(keyRow)) {
                continue;
            }
            appliedItems.add(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
    }

    /** Measure 시트에 해당 키가 없을 때, 그 키에 묶인 Task/Potential 행 전부 MEASURE_NOT_RESOLVED 로 notApplied 추가. */
    private void addNotAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, List<MassUploadNotAppliedItemDto> notAppliedItems) {
        MassUploadErrorCode err = MassUploadErrorCode.MEASURE_NOT_RESOLVED;
        for (var row : dto.getTaskRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
        for (var row : dto.getPotentialRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
    }

    /**
     * OH Account 검증용 유효 코드 Set.
     * account level 2 이면서 AC0052(Others KPIS Child)는 제외한 코드만 포함.
     */
    private Set<String> buildOhAccountValidCodes(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        String excludeCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        return list.stream()
                .filter(a -> a.getLevel() != null && a.getLevel() == 2)
                .filter(a -> !excludeCode.equals(a.getCode()))
                .map(MeasureAccount::getCode)
                .collect(Collectors.toSet());
    }

    /**
     * OH Account 검증용 name_en → code 맵.
     * level 2, AC0052 제외, nameEn이 있는 계정만. 엑셀 영문명으로 코드 조회 시 사용.
     */
    private Map<String, String> buildOhAccountNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        String excludeCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureAccount a : list) {
            if (a.getLevel() != null && a.getLevel() == 2 && !excludeCode.equals(a.getCode())
                    && a.getNameEn() != null && !a.getNameEn().isBlank()) {
                map.put(a.getNameEn().trim().toLowerCase(), a.getCode());
            }
        }
        return map;
    }

    /**
     * Module 컬럼 검증: 이름으로 모듈 존재 여부 + staffing 전원 지정 여부.
     * <ul>
     *   <li>Module 셀 비어 있으면 검사 생략(통과).</li>
     *   <li>값이 있으면: 해당 사업에 동일 이름(대소문자 무시) 모듈이 있는지 조회 → 없으면 MODULE_NOT_FOUND.</li>
     *   <li>모듈이 있으면: PMO·Module Leader·Module Controller·Board Coach 전원 지정 여부 확인 → 미비 시 MODULE_STAFFING_INCOMPLETE.</li>
     * </ul>
     *
     * @return 검증 통과 시 true, 실패 시 notApplied 추가 후 false
     */
    private boolean isModuleValid(MeasureUploadRowDto measureRow, int rowNum,
                                  Map<String, NodeModule> moduleByName,
                                  List<MassUploadNotAppliedItemDto> notAppliedItems) {
        String moduleName = cell(measureRow, MassUploadHeader.MODULE);
        if (moduleName == null || moduleName.isBlank()) {
            return true;
        }
        String key = moduleName.trim().toLowerCase();
        NodeModule module = moduleByName != null ? moduleByName.get(key) : null;
        if (module == null) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MODULE, MassUploadErrorCode.MODULE_NOT_FOUND, moduleName.trim()));
            return false;
        }
        if (!isModuleStaffingComplete(module)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MODULE, MassUploadErrorCode.MODULE_STAFFING_INCOMPLETE, moduleName.trim()));
            return false;
        }
        return true;
    }

    /**
     * Module staffing 전원 지정 여부.
     * PMO, Module Leader, Module Controller, Board Coach 네 역할이 모두 non-null이어야 true.
     */
    private static boolean isModuleStaffingComplete(NodeModule module) {
        return module != null
                && module.getPmoId() != null
                && module.getModuleLeaderId() != null
                && module.getModuleControllerId() != null
                && module.getBoardCoachId() != null;
    }

    /**
     * 사업별 Module 이름 → NodeModule 맵 생성.
     * NodeTreeQueryPort로 해당 사업의 활성·비tmp 모듈 목록을 조회한 뒤,
     * 모듈 이름(trim 후 소문자)을 키로 하는 맵을 만든다. Module 컬럼 값으로 이름 검색 시 사용.
     */
    private Map<String, NodeModule> buildModuleByNameMap(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return Map.of();
        }
        List<NodeModule> list = nodeTreeQueryPort.findModulesByBusinessId(nodeBusinessId);
        Map<String, NodeModule> map = new LinkedHashMap<>();
        for (NodeModule m : list) {
            if (m.getName() != null && !m.getName().isBlank()) {
                map.put(m.getName().trim().toLowerCase(), m);
            }
        }
        return map;
    }

    /**
     * OH Account 셀 값 검증.
     * 비어 있으면 통과. 값이 있으면 코드 그대로 또는 name_en으로 조회한 코드가 유효 목록(level 2, AC0052 제외)에 있는지 확인.
     * 무효 시 notApplied 추가 후 false 반환.
     */
    private boolean isOhAccountValid(MeasureUploadRowDto measureRow,
                                     Set<String> ohAccountValidCodes,
                                     Map<String, String> ohAccountNameEnToCode,
                                     List<MassUploadNotAppliedItemDto> notAppliedItems) {
        String value = cell(measureRow, MassUploadHeader.OH_ACCOUNT);
        if (value == null || value.isBlank()) {
            return true;
        }
        String trimmed = value.trim();
        if (ohAccountValidCodes.contains(trimmed)) {
            return true;
        }
        String codeByName = ohAccountNameEnToCode.get(trimmed.toLowerCase());
        if (codeByName != null && ohAccountValidCodes.contains(codeByName)) {
            return true;
        }
        notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, measureRow.getRowNumber(),
                MassUploadHeader.OH_ACCOUNT, MassUploadErrorCode.OH_ACCOUNT_INVALID, value));
        return false;
    }

    /** Measure 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Task 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Potential 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /**
     * 연도 문자열 파싱. "2026" 또는 "Y2026" 형식 지원 (Y 접두어 제거 후 4자리 숫자 사용).
     * 1900~2100 범위만 유효. Measure 기간·Potential 컬럼명 연도 추출에도 사용.
     */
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

    /** notApplied 항목 생성. 시트·행·필드·에러코드·입력값을 담아 반환. */
    private static MassUploadNotAppliedItemDto notApplied(String sheet, Integer row, String field, MassUploadErrorCode errorCode, String value) {
        return MassUploadNotAppliedItemDto.builder()
                .sheet(sheet)
                .row(row)
                .field(field)
                .errorCode(errorCode.getCode())
                .message(errorCode.getDefaultMessage())
                .value(value)
                .actionHint(errorCode.getActionHint())
                .build();
    }
}
