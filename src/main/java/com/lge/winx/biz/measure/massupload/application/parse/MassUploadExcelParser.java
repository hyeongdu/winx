package com.lge.winx.biz.measure.massupload.application.parse;

import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Mass Upload 엑셀 파서.
 * <p>1·2·3번 시트를 순서대로 Measure, Task, Potential 로 읽음. 헤더=5행, 데이터=6행~, 열=B열~.</p>
 */
@Component
public class MassUploadExcelParser {

    private static final Logger log = LoggerFactory.getLogger(MassUploadExcelParser.class);

    /** 헤더 행 (0-based). 엑셀 5행 */
    private static final int HEADER_ROW_INDEX = 4;
    /** 데이터 시작 행 (0-based). 엑셀 6행 */
    private static final int FIRST_DATA_ROW_INDEX = 5;
    /** 첫 데이터 열 (0-based). B열 */
    private static final int FIRST_COLUMN_INDEX = 1;

    /** 응답/검증에서 사용하는 시트 라벨: 1번 시트 */
    public static final String SHEET_MEASURE_UPLOAD = "Measure Upload";
    /** 응답/검증에서 사용하는 시트 라벨: 2번 시트 */
    public static final String SHEET_TASK_UPLOAD = "Task Upload";
    /** 응답/검증에서 사용하는 시트 라벨: 3번 시트 */
    public static final String SHEET_POTENTIAL_UPLOAD = "Potential Upload";

    private static final int SHEET_INDEX_MEASURE = 0;
    private static final int SHEET_INDEX_TASK = 1;
    private static final int SHEET_INDEX_POTENTIAL = 2;
    private static final int REQUIRED_SHEET_COUNT = 3;

    /**
     * 엑셀 스트림 파싱. 1·2·3번째 시트를 순서대로 읽고, 각 시트는 1행=헤더, 2행~=데이터.
     *
     * @param inputStream 업로드 파일 입력 스트림 (xlsx)
     * @return 3개 시트 데이터 행 목록 + 파싱 에러 메시지(있을 경우)
     */
    public MassUploadParseResult parse(InputStream inputStream) {
        List<String> parseErrors = new ArrayList<>();
        List<MeasureUploadRowDto> measureRows = new ArrayList<>();
        List<TaskUploadRowDto> taskRows = new ArrayList<>();
        List<PotentialUploadRowDto> potentialRows = new ArrayList<>();

        log.info("[MassUpload] parse start");

        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            int numberOfSheets = workbook.getNumberOfSheets();
            log.info("[MassUpload] workbook opened, numberOfSheets={}", numberOfSheets);
            for (int i = 0; i < numberOfSheets; i++) {
                log.info("[MassUpload] sheet[{}] name='{}'", i, workbook.getSheetName(i));
            }

            if (numberOfSheets < REQUIRED_SHEET_COUNT) {
                parseErrors.add("SHEET_COUNT: Need at least 3 sheets (1st=Measure, 2nd=Task, 3rd=Potential). Found " + numberOfSheets + ".");
                log.warn("[MassUpload] sheet count insufficient: {} < {}", numberOfSheets, REQUIRED_SHEET_COUNT);
            } else {
                measureRows = readSheet(workbook, SHEET_INDEX_MEASURE, SHEET_MEASURE_UPLOAD, parseErrors,
                        (rowNum, cells) -> MeasureUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
                log.info("[MassUpload] 1st sheet (Measure) rows={}", measureRows.size());

                taskRows = readSheet(workbook, SHEET_INDEX_TASK, SHEET_TASK_UPLOAD, parseErrors,
                        (rowNum, cells) -> TaskUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
                log.info("[MassUpload] 2nd sheet (Task) rows={}", taskRows.size());

                potentialRows = readSheet(workbook, SHEET_INDEX_POTENTIAL, SHEET_POTENTIAL_UPLOAD, parseErrors,
                        (rowNum, cells) -> PotentialUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
                log.info("[MassUpload] 3rd sheet (Potential) rows={}", potentialRows.size());
            }

            int totalRows = measureRows.size() + taskRows.size() + potentialRows.size();
            log.info("[MassUpload] totalRows={} (measure={}, task={}, potential={})", totalRows, measureRows.size(), taskRows.size(), potentialRows.size());

            if (parseErrors.isEmpty() && totalRows == 0) {
                parseErrors.add("NO_DATA: No data rows in first 3 sheets. Each sheet must have header row and at least one data row.");
                log.warn("[MassUpload] no data rows in any sheet");
            }
            if (!parseErrors.isEmpty()) {
                log.warn("[MassUpload] parseErrors={}", parseErrors);
            }
        } catch (Exception e) {
            String msg = "FILE_EMPTY_OR_INVALID: " + (e.getMessage() != null ? e.getMessage() : "파일 형식 오류");
            parseErrors.add(msg);
            log.error("[MassUpload] parse failed", e);
        }

        log.info("[MassUpload] parse end, totalRows={}, parseErrors={}", measureRows.size() + taskRows.size() + potentialRows.size(), parseErrors.size());
        return MassUploadParseResult.builder()
                .measureRows(measureRows)
                .taskRows(taskRows)
                .potentialRows(potentialRows)
                .parseErrors(parseErrors.isEmpty() ? null : parseErrors)
                .build();
    }

    /** 시트 1개 읽기: 헤더=5행(인덱스 4), 데이터=6행~(인덱스 5~), 열=B열~(인덱스 1~). */
    private <T> List<T> readSheet(Workbook workbook, int sheetIndex, String sheetLabel, List<String> parseErrors,
                                  RowDtoFactory<T> factory) {
        int numberOfSheets = workbook.getNumberOfSheets();
        if (sheetIndex >= numberOfSheets) {
            log.warn("[MassUpload] sheet index {} out of range (numberOfSheets={})", sheetIndex, numberOfSheets);
            return new ArrayList<>();
        }
        Sheet sheet = workbook.getSheetAt(sheetIndex);
        String actualSheetName = workbook.getSheetName(sheetIndex);
        int lastRowNum = sheet.getLastRowNum();
        log.info("[MassUpload] sheet[{}] name='{}' lastRowNum={} (header=row5, data=row6~, need lastRowNum>={})", sheetIndex + 1, actualSheetName, lastRowNum, FIRST_DATA_ROW_INDEX);

        if (lastRowNum < HEADER_ROW_INDEX) {
            log.warn("[MassUpload] sheet[{}] skipped: no header row (lastRowNum={}, need row 5 as header)", sheetIndex + 1, lastRowNum);
            return new ArrayList<>();
        }
        Row headerRow = sheet.getRow(HEADER_ROW_INDEX);
        if (headerRow == null) {
            log.warn("[MassUpload] sheet[{}] header row (row 5) is null", sheetIndex + 1);
            return new ArrayList<>();
        }
        int lastCellNum = headerRow.getLastCellNum();
        if (lastCellNum <= FIRST_COLUMN_INDEX) {
            log.warn("[MassUpload] sheet[{}] no columns from B (lastCellNum={})", sheetIndex + 1, lastCellNum);
            return new ArrayList<>();
        }
        List<String> headers = new ArrayList<>();
        for (int c = FIRST_COLUMN_INDEX; c < lastCellNum; c++) {
            Cell cell = headerRow.getCell(c);
            headers.add(getCellString(cell));
        }
        log.debug("[MassUpload] sheet[{}] headers(B~)={}", sheetIndex + 1, headers.stream().limit(15).collect(Collectors.joining(", ")) + (headers.size() > 15 ? "..." : ""));

        if (lastRowNum < FIRST_DATA_ROW_INDEX) {
            log.warn("[MassUpload] sheet[{}] skipped: no data rows (lastRowNum={}, need row 6+)", sheetIndex + 1, lastRowNum);
            return new ArrayList<>();
        }
        List<T> rows = new ArrayList<>();
        for (int i = FIRST_DATA_ROW_INDEX; i <= lastRowNum; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            Map<String, String> cells = new HashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                String header = headers.get(c);
                if (header == null || header.isBlank()) {
                    header = "col" + c;
                }
                Cell cell = row.getCell(c + FIRST_COLUMN_INDEX);
                cells.put(header.trim(), getCellString(cell));
            }
            int rowNumber = i + 1;
            T dto = factory.create(rowNumber, cells);
            rows.add(dto);
        }
        log.debug("[MassUpload] sheet[{}] name='{}' dataRows={}", sheetIndex + 1, actualSheetName, rows.size());
        return rows;
    }

    /** 셀 값을 문자열로 반환. STRING/NUMERIC/BOOLEAN/FORMULA 처리, null/빈 셀은 "". */
    private String getCellString(Cell cell) {
        if (cell == null) {
            return "";
        }
        CellType type = cell.getCellType();
        if (type == CellType.STRING) {
            return cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
        }
        if (type == CellType.NUMERIC) {
            double n = cell.getNumericCellValue();
            if (n == (long) n) {
                return String.valueOf((long) n);
            }
            return String.valueOf(n);
        }
        if (type == CellType.BOOLEAN) {
            return String.valueOf(cell.getBooleanCellValue());
        }
        if (type == CellType.FORMULA) {
            try {
                return cell.getStringCellValue();
            } catch (Exception e) {
                return String.valueOf(cell.getNumericCellValue());
            }
        }
        return "";
    }

    /** 행 번호(1-based)와 컬럼명→값 Map으로 시트별 Row DTO 생성 */
    @FunctionalInterface
    private interface RowDtoFactory<T> {
        T create(int rowNum, Map<String, String> cells);
    }
}
