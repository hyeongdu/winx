package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * DB 조회가 없어도 판정 가능한 "시트 내부" 검증 + 일부 사전 수집(통화/기간)을 수행한다.
 * <p>
 * - 중복/헤더 충돌/기간 밖 입력 등은 초기에 컷하여 이후 단계 복잡도를 낮춘다.
 * - key별 통화/기간 정보는 이후 교차 검증에서 재사용된다.
 * </p>
 */
final class MassUploadSheetOnlyValidator {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;

    MassUploadSheetOnlyValidator(MassUploadMeasureQueryPort massUploadMeasureQueryPort) {
        this.massUploadMeasureQueryPort = massUploadMeasureQueryPort;
    }

    SheetOnlyOutput validate(Long nodeBusinessId,
                             Map<String, MeasureTaskPotentialDto> map,
                             MassUploadParseResult parseResult,
                             MassUploadValidationCollector out) {
        // 시트별 검증·수집(각 단계에서 out에 notApplied 누적 가능)
        MeasureSheetPhaseResult measure = validateMeasureSheet(parseResult, out); // Measure: 중복·헤더·통화
        Set<String> taskDuplicateKeyRows = validateTaskSheet(map, out); // Task: trackingId 중복
        PotentialAccount2PhaseResult potentialAcct = validatePotentialAccount2AndCurrency(map, out); // Potential: Account2 중복·통화 집합
        PotentialYearPhaseResult year = validatePotentialYearBounds(nodeBusinessId, map, out); // Potential: 연도 vs Measure 기간
        // MassUploadValidationContext 및 이후 교차 검증(통화·applied 제외 키 등)에 넘길 스냅샷
        return new SheetOnlyOutput(
                measure.duplicateMeasureIds(),
                taskDuplicateKeyRows,
                potentialAcct.potentialAccount2DuplicateKeyRows(),
                year.potentialYearOutKeyRows(),
                measure.keyToMeasureCurrency(),
                potentialAcct.keyToPotentialCurrencies(),
                year.keyToYearRange()
        );
    }

    /** Measure 시트: ID·Mapping code 중복, Cost Center+Department 동시 컬럼, 키별 통화 수집. */
    private MeasureSheetPhaseResult validateMeasureSheet(MassUploadParseResult parseResult, MassUploadValidationCollector out) {
        List<MeasureUploadRowDto> measureRows = parseResult.getMeasureRows() != null ? parseResult.getMeasureRows() : List.of();

        Map<String, List<Integer>> measureIdToRows = new LinkedHashMap<>();
        Map<String, List<Integer>> mappingCodeToRows = new LinkedHashMap<>();
        Map<String, String> keyToMeasureCurrency = new LinkedHashMap<>();

        for (MeasureUploadRowDto row : measureRows) {
            String mid = cell(row, MassUploadHeader.MEASURE_ID);
            String mcode = cell(row, MassUploadHeader.MAPPING_CODE);
            String cur = cell(row, MassUploadHeader.CURRENCY);
            if (mid != null && !mid.isBlank()) {
                String key = mid.trim();
                measureIdToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getRowNumber());
                if (cur != null && !cur.isBlank()) {
                    keyToMeasureCurrency.put(key, cur.trim());
                }
            }
            if (mcode != null && !mcode.isBlank()) {
                String key = mcode.trim();
                mappingCodeToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getRowNumber());
                if (cur != null && !cur.isBlank()) {
                    keyToMeasureCurrency.put(key, cur.trim());
                }
            }
        }

        Set<String> duplicateMeasureIds = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : measureIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicateMeasureIds.add(e.getKey());
                MassUploadErrorCode err = MassUploadErrorCode.MEASURE_ID_DUPLICATE_IN_SHEET;
                for (Integer rowNum : e.getValue()) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, err, e.getKey()));
                }
            }
        }

        for (Map.Entry<String, List<Integer>> e : mappingCodeToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                MassUploadErrorCode err = MassUploadErrorCode.MAPPING_CODE_DUPLICATE_IN_SHEET;
                for (int i = 1; i < e.getValue().size(); i++) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, e.getValue().get(i), MassUploadHeader.MAPPING_CODE, err, e.getKey()));
                }
            }
        }

        if (!measureRows.isEmpty()) {
            Map<String, String> firstCells = measureRows.get(0).getCells();
            if (firstCells != null
                    && MassUploadCellUtil.hasHeader(firstCells, MassUploadHeader.COST_CENTER)
                    && MassUploadCellUtil.hasHeader(firstCells, MassUploadHeader.DEPARTMENT)) {
                for (MeasureUploadRowDto row : measureRows) {
                    String tid = cell(row, MassUploadHeader.MEASURE_ID);
                    String mcode = cell(row, MassUploadHeader.MAPPING_CODE);
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, row.getRowNumber(),
                            MassUploadHeader.COST_CENTER, MassUploadErrorCode.COST_CENTER_AND_DEPARTMENT_BOTH_PRESENT, null,
                            tid != null && !tid.isBlank() ? tid.trim() : null,
                            mcode != null && !mcode.isBlank() ? mcode.trim() : null));
                }
            }
        }

        return new MeasureSheetPhaseResult(duplicateMeasureIds, keyToMeasureCurrency);
    }

    /** Task 시트: 동일 Map 키 + 동일 Task trackingId 중복. */
    private static Set<String> validateTaskSheet(Map<String, MeasureTaskPotentialDto> map, MassUploadValidationCollector out) {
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
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, rowNum, MassUploadHeader.TASK_TRACKING_ID,
                            MassUploadErrorCode.TASK_TRACKING_ID_DUPLICATE_IN_SHEET, taskIdPart));
                }
            }
        }
        return taskDuplicateKeyRows;
    }

    /** Potential 시트: Account2 텍스트 중복(키+정규화값 기준), 키별 Potential 통화 집합 수집. */
    private static PotentialAccount2PhaseResult validatePotentialAccount2AndCurrency(
            Map<String, MeasureTaskPotentialDto> map,
            MassUploadValidationCollector out) {
        Map<String, Map<String, List<Integer>>> keyToAccount2TextRows = new LinkedHashMap<>();
        Map<String, Set<String>> keyToPotentialCurrencies = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
                if (account2 != null && !account2.isBlank()) {
                    String normalized = account2.trim().toLowerCase();
                    keyToAccount2TextRows
                            .computeIfAbsent(key, k -> new LinkedHashMap<>())
                            .computeIfAbsent(normalized, k -> new ArrayList<>())
                            .add(row.getRowNumber());
                }
                String potentialCurrency = cellPotential(row, MassUploadHeader.CURRENCY);
                if (potentialCurrency != null && !potentialCurrency.isBlank()) {
                    keyToPotentialCurrencies
                            .computeIfAbsent(key, k -> new HashSet<>())
                            .add(potentialCurrency.trim());
                }
            }
        }
        Set<String> potentialAccount2DuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, Map<String, List<Integer>>> e : keyToAccount2TextRows.entrySet()) {
            String key = e.getKey();
            for (Map.Entry<String, List<Integer>> valueEntry : e.getValue().entrySet()) {
                List<Integer> rowsForAccount2 = valueEntry.getValue();
                if (rowsForAccount2.size() > 1) {
                    for (Integer rowNum : rowsForAccount2) {
                        potentialAccount2DuplicateKeyRows.add(key + "|" + rowNum);
                        out.addNotApplied(notApplied(
                                MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                                rowNum,
                                MassUploadHeader.ACCOUNT2,
                                MassUploadErrorCode.POTENTIAL_ACCOUNT2_DUPLICATE_IN_SHEET,
                                valueEntry.getKey()
                        ));
                    }
                }
            }
        }
        return new PotentialAccount2PhaseResult(potentialAccount2DuplicateKeyRows, keyToPotentialCurrencies);
    }

    /**
     * Potential 연도: 키별 Measure 기간(DB 또는 신규 행 Start/End) 수집 후,
     * 기간 밖 연도 컬럼에 값이 있으면 notApplied.
     */
    private PotentialYearPhaseResult validatePotentialYearBounds(
            Long nodeBusinessId,
            Map<String, MeasureTaskPotentialDto> map,
            MassUploadValidationCollector out) {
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
                if (measureOpt.isPresent() && nodeBusinessId != null && nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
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
                            out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), colName,
                                    MassUploadErrorCode.POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD, val));
                            break;
                        }
                    }
                }
            }
        }
        return new PotentialYearPhaseResult(potentialYearOutKeyRows, keyToYearRange);
    }

    record SheetOnlyOutput(
            Set<String> duplicateMeasureIds,
            Set<String> taskDuplicateKeyRows,
            Set<String> potentialAccount2DuplicateKeyRows,
            Set<String> potentialYearOutKeyRows,
            Map<String, String> keyToMeasureCurrency,
            Map<String, Set<String>> keyToPotentialCurrencies,
            Map<String, int[]> keyToYearRange
    ) {
    }

    private record MeasureSheetPhaseResult(Set<String> duplicateMeasureIds, Map<String, String> keyToMeasureCurrency) {
    }

    private record PotentialAccount2PhaseResult(
            Set<String> potentialAccount2DuplicateKeyRows,
            Map<String, Set<String>> keyToPotentialCurrencies
    ) {
    }

    private record PotentialYearPhaseResult(Set<String> potentialYearOutKeyRows, Map<String, int[]> keyToYearRange) {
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

    private static com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto notApplied(
            String sheet,
            Integer row,
            String field,
            MassUploadErrorCode errorCode,
            String value
    ) {
        return com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto.builder()
                .sheet(sheet)
                .row(row)
                .field(field)
                .errorCode(errorCode.getCode())
                .message(errorCode.getDefaultMessage())
                .value(value)
                .actionHint(errorCode.getActionHint())
                .trackingId(null)
                .mappingCode(null)
                .build();
    }

    private static com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto notApplied(
            String sheet,
            Integer row,
            String field,
            MassUploadErrorCode errorCode,
            String value,
            String trackingId,
            String mappingCode
    ) {
        return com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto.builder()
                .sheet(sheet)
                .row(row)
                .field(field)
                .errorCode(errorCode.getCode())
                .message(errorCode.getDefaultMessage())
                .value(value)
                .actionHint(errorCode.getActionHint())
                .trackingId(trackingId)
                .mappingCode(mappingCode)
                .build();
    }
}

