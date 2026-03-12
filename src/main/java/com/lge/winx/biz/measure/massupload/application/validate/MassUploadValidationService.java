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
 * Mass Upload 검증. 스펙 5.1~5.4, 7: Measure/Task/Potential 행별 검증 후 applied/notApplied 구분.
 * <p>DB 미반영. 검증 통과 건만 이후 적용 단계에서 반영.</p>
 */
@Service
@RequiredArgsConstructor
public class MassUploadValidationService {

    private static final String COL_MEASURE_ID = "Measure ID";
    private static final String COL_MAPPING_CODE = "Mapping Code";
    /** Task Upload: Task trackingId (스펙 2-4) */
    private static final String COL_TASK_TRACKING_ID = "Task trackingId";
    /** Potential Upload: No = Potential tracking_id (스펙 3-4, 3-13) */
    private static final String COL_POTENTIAL_NO = "No";
    /** Measure Upload: 기간 (스펙 3-5a) */
    private static final String COL_START_YEAR = "Start Year";
    private static final String COL_END_YEAR = "End Year";
    /** Measure Upload: OH Account (account level 2, AC0052 제외) */
    private static final String COL_OH_ACCOUNT = "OH Account";

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    /**
     * 파싱·Map 구성 결과를 검증. Measure ID 중복, mappingCode 중복, Measure 존재·소속, 신규 행 mappingCode 필수 등 적용.
     *
     * @param nodeBusinessId 사업 ID
     * @param map            MapBuilder 결과 (키=Measure ID 또는 Mapping code)
     * @param parseResult    파싱 결과 (중복 검사는 시트 원본 행 기준)
     * @return appliedItems + notAppliedItems (스펙 6.1 응답 생성용)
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

        // 1) Measure 시트 원본 행 기준으로 Measure ID·mappingCode 중복 검사 (스펙 1-1, 1-2)
        List<MeasureUploadRowDto> measureRows = parseResult.getMeasureRows() != null ? parseResult.getMeasureRows() : List.of();

        Map<String, List<Integer>> measureIdToRows = new LinkedHashMap<>();
        Map<String, List<Integer>> mappingCodeToRows = new LinkedHashMap<>();
        for (MeasureUploadRowDto row : measureRows) {
            String mid = cell(row, COL_MEASURE_ID);
            String mcode = cell(row, COL_MAPPING_CODE);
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
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, COL_MEASURE_ID, err, e.getKey()));
                }
            }
        }

        // 동일 mappingCode 2행 이상 → 두 번째 이후 행만 notApplied (스펙 1-2, 첫 번째 행은 applied 가능)
        for (Map.Entry<String, List<Integer>> e : mappingCodeToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                MassUploadErrorCode err = MassUploadErrorCode.MAPPING_CODE_DUPLICATE_IN_SHEET;
                for (int i = 1; i < e.getValue().size(); i++) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, e.getValue().get(i), COL_MAPPING_CODE, err, e.getKey()));
                }
            }
        }

        // 1b) Task: 같은 Measure + 같은 Task trackingId 2행 이상 → 해당 행 전부 notApplied (스펙 2-4)
        Map<String, List<Integer>> taskKeyIdToRows = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (TaskUploadRowDto row : entry.getValue().getTaskRows()) {
                String taskId = cellTask(row, COL_TASK_TRACKING_ID);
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
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, rowNum, COL_TASK_TRACKING_ID, MassUploadErrorCode.TASK_TRACKING_ID_DUPLICATE_IN_SHEET, taskIdPart));
                }
            }
        }

        // 1c) Potential: 같은 Measure + 같은 No 2행 이상 → 해당 행 전부 notApplied (스펙 3-4). No 비어 있음 (3-13). 연도 기간 밖 (3-5a).
        Map<String, List<Integer>> potentialKeyNoToRows = new LinkedHashMap<>();
        Set<String> potentialNoEmptyKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                String no = cellPotential(row, COL_POTENTIAL_NO);
                if (no == null || no.isBlank()) {
                    potentialNoEmptyKeyRows.add(key + "|" + row.getRowNumber());
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), COL_POTENTIAL_NO, MassUploadErrorCode.POTENTIAL_NO_REQUIRED, null));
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
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, rowNum, COL_POTENTIAL_NO, MassUploadErrorCode.POTENTIAL_NO_DUPLICATE_IN_SHEET, noPart));
                }
            }
        }

        // 키별 Measure 기간(Start Year ~ End Year). DB(measureId) 또는 Measure 시트 셀(신규) (스펙 3-5a)
        Map<String, int[]> keyToYearRange = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureUploadRowDto measureRow = entry.getValue().getMeasureRow();
            if (measureRow == null) {
                continue;
            }
            String measureId = cell(measureRow, COL_MEASURE_ID);
            if (measureId != null && !measureId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isPresent() && nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    NodeMeasure m = measureOpt.get();
                    if (m.getStartYear() != null && m.getEndYear() != null) {
                        keyToYearRange.put(key, new int[]{m.getStartYear(), m.getEndYear()});
                    }
                }
            } else {
                Integer startY = parseYear(cell(measureRow, COL_START_YEAR));
                Integer endY = parseYear(cell(measureRow, COL_END_YEAR));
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

        // 2) 키별 검증: Measure 존재·소속, 신규 행 mappingCode 필수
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
            String measureId = cell(measureRow, COL_MEASURE_ID);
            String mappingCode = cell(measureRow, COL_MAPPING_CODE);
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
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, COL_MEASURE_ID, MassUploadErrorCode.MEASURE_ID_NOT_FOUND, measureId));
                    continue;
                }
                if (!nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, COL_MEASURE_ID, MassUploadErrorCode.MEASURE_ID_BUSINESS_MISMATCH, measureId));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems)) {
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
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, COL_MAPPING_CODE, MassUploadErrorCode.MAPPING_CODE_REQUIRED_FOR_NEW_ROW, null));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems)) {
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

    private void addNotAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, List<MassUploadNotAppliedItemDto> notAppliedItems) {
        MassUploadErrorCode err = MassUploadErrorCode.MEASURE_NOT_RESOLVED;
        for (var row : dto.getTaskRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), COL_MEASURE_ID, err, null));
        }
        for (var row : dto.getPotentialRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), COL_MEASURE_ID, err, null));
        }
    }

    /** OH Account: account level 2 중 AC0052 제외한 코드 Set */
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

    /** OH Account: nameEn → code Map (level 2, AC0052 제외) */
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

    /** OH Account 셀 값이 있으면 유효한지 검사. 무효 시 notApplied 추가 후 false */
    private boolean isOhAccountValid(MeasureUploadRowDto measureRow,
                                     Set<String> ohAccountValidCodes,
                                     Map<String, String> ohAccountNameEnToCode,
                                     List<MassUploadNotAppliedItemDto> notAppliedItems) {
        String value = cell(measureRow, COL_OH_ACCOUNT);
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
                COL_OH_ACCOUNT, MassUploadErrorCode.OH_ACCOUNT_INVALID, value));
        return false;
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

    /** 연도 파싱. "2026" 또는 "Y2026" 형식 지원 (Y 접두어 제거 후 뒤 4자리 사용). 컬럼명 연도 추출에도 사용. */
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
