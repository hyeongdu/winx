package com.lge.winx.biz.measure.massupload.application.parse;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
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
            if (numberOfSheets < REQUIRED_SHEET_COUNT) {
                parseErrors.add("SHEET_COUNT: Need at least 3 sheets (1st=Measure, 2nd=Task, 3rd=Potential). Found " + numberOfSheets + ".");
                log.warn("[MassUpload] sheets={} (need >=3)", numberOfSheets);
            } else {
                measureRows = readSheet(workbook, SHEET_INDEX_MEASURE, SHEET_MEASURE_UPLOAD, parseErrors,
                        (rowNum, cells) -> MeasureUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
                taskRows = readSheet(workbook, SHEET_INDEX_TASK, SHEET_TASK_UPLOAD, parseErrors,
                        (rowNum, cells) -> TaskUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
                potentialRows = readSheet(workbook, SHEET_INDEX_POTENTIAL, SHEET_POTENTIAL_UPLOAD, parseErrors,
                        (rowNum, cells) -> PotentialUploadRowDto.builder().rowNumber(rowNum).cells(cells).build());
            }

            int totalRows = measureRows.size() + taskRows.size() + potentialRows.size();
            if (parseErrors.isEmpty() && totalRows == 0) {
                parseErrors.add("NO_DATA: No data rows in first 3 sheets. Each sheet must have header row and at least one data row.");
                log.warn("[MassUpload] no data rows");
            }
            if (!parseErrors.isEmpty()) {
                log.warn("[MassUpload] parseErrors={}", parseErrors);
            }
            log.info("[MassUpload] parse done | M={} T={} P={} errors={}", measureRows.size(), taskRows.size(), potentialRows.size(), parseErrors.size());
            logParsedDro(measureRows, taskRows, potentialRows);
        } catch (Exception e) {
            String msg = "FILE_EMPTY_OR_INVALID: " + (e.getMessage() != null ? e.getMessage() : "파일 형식 오류");
            parseErrors.add(msg);
            log.error("[MassUpload] parse failed", e);
        }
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
            log.warn("[MassUpload] sheet[{}] out of range (sheets={})", sheetIndex + 1, numberOfSheets);
            return new ArrayList<>();
        }
        Sheet sheet = workbook.getSheetAt(sheetIndex);
        String actualSheetName = workbook.getSheetName(sheetIndex);
        int lastRowNum = sheet.getLastRowNum();
        log.debug("[MassUpload] sheet[{}] '{}' lastRowNum={}", sheetIndex + 1, actualSheetName, lastRowNum);

        if (lastRowNum < HEADER_ROW_INDEX) {
            log.warn("[MassUpload] sheet[{}] no header row", sheetIndex + 1);
            return new ArrayList<>();
        }
        Row headerRow = sheet.getRow(HEADER_ROW_INDEX);
        if (headerRow == null) {
            log.warn("[MassUpload] sheet[{}] header null", sheetIndex + 1);
            return new ArrayList<>();
        }
        int lastCellNum = headerRow.getLastCellNum();
        if (lastCellNum <= FIRST_COLUMN_INDEX) {
            log.warn("[MassUpload] sheet[{}] no columns from B", sheetIndex + 1);
            return new ArrayList<>();
        }
        List<String> headers = new ArrayList<>();
        for (int c = FIRST_COLUMN_INDEX; c < lastCellNum; c++) {
            headers.add(resolveHeaderText(sheet, HEADER_ROW_INDEX, c));
        }
        log.debug("[MassUpload] sheet[{}] headers(B~)={}", sheetIndex + 1, headers.stream().limit(15).collect(Collectors.joining(", ")) + (headers.size() > 15 ? "..." : ""));

        if (lastRowNum < FIRST_DATA_ROW_INDEX) {
            log.warn("[MassUpload] sheet[{}] no data rows", sheetIndex + 1);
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
            // Measure ID·Mapping code 둘 다 비어 있으면 해당 행 무시 (빈 줄 스킵)
            String measureIdVal = MassUploadCellUtil.getCellValueByHeader(cells, MassUploadHeader.MEASURE_ID);
            String mappingCodeVal = MassUploadCellUtil.getCellValueByHeader(cells, MassUploadHeader.MAPPING_CODE);
            if ((measureIdVal == null || measureIdVal.isBlank()) && (mappingCodeVal == null || mappingCodeVal.isBlank())) {
                continue;
            }
            int rowNumber = i + 1;
            T dto = factory.create(rowNumber, cells);
            rows.add(dto);
        }
        log.debug("[MassUpload] sheet[{}] name='{}' dataRows={}", sheetIndex + 1, actualSheetName, rows.size());
        return rows;
    }

    /**
     * 헤더 행 셀 문자열. 값이 비어 있으면(병합으로 본문이 좌상단에만 있는 경우 등)
     * 해당 좌표가 속한 {@link CellRangeAddress} 의 첫 셀 값을 사용한다.
     * 그렇지 않으면 Potential 월 합산 로직이 {@code 202601 (Plan)} 형 키를 찾지 못해
     * {@code col20} 등으로만 매핑되고 연도 금액 합이 0이 될 수 있다.
     */
    private String resolveHeaderText(Sheet sheet, int headerRowIndex, int colIndex) {
        Row row = sheet.getRow(headerRowIndex);
        if (row == null) {
            return "";
        }
        Cell cell = row.getCell(colIndex);
        String s = getCellString(cell);
        if (s != null && !s.isBlank()) {
            return s.trim();
        }
        int n = sheet.getNumMergedRegions();
        for (int i = 0; i < n; i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.isInRange(headerRowIndex, colIndex)) {
                Row r0 = sheet.getRow(region.getFirstRow());
                if (r0 == null) {
                    return "";
                }
                Cell c0 = r0.getCell(region.getFirstColumn());
                return getCellString(c0).trim();
            }
        }
        return "";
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
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().toString(); // yyyy-MM-dd
            }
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
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().toString();
            }
            try {
                return cell.getStringCellValue();
            } catch (Exception e) {
                double n = cell.getNumericCellValue();
                if (n == (long) n) {
                    return String.valueOf((long) n);
                }
                return String.valueOf(n);
            }
        }
        return "";
    }

    /** 파싱 완료 후 전체 DRO(Data Row Overview) 요약 로그. */
    private void logParsedDro(List<MeasureUploadRowDto> measureRows,
                              List<TaskUploadRowDto> taskRows,
                              List<PotentialUploadRowDto> potentialRows) {
        StringBuilder sb = new StringBuilder("[MassUpload] parsed DRO\n");

        sb.append("  [Measure] ").append(measureRows.size()).append(" rows\n");
        for (MeasureUploadRowDto r : measureRows) {
            Map<String, String> c = r.getCells();
            String mid    = v(c, MassUploadHeader.MEASURE_ID);
            String mcode  = v(c, MassUploadHeader.MAPPING_CODE);
            String name   = v(c, MassUploadHeader.MEASURE_NAME);
            String status = v(c, MassUploadHeader.MEASURE_STATUS);
            String level  = v(c, MassUploadHeader.MEASURE_LEVEL);
            sb.append(String.format("    row=%-3d measureId=%-8s mapping=%-4s status=%-12s level=%-3s name=%s%n",
                    r.getRowNumber(), mid, mcode, status, level,
                    name != null && name.length() > 50 ? name.substring(0, 50) + "…" : name));
        }

        sb.append("  [Task] ").append(taskRows.size()).append(" rows\n");
        for (TaskUploadRowDto r : taskRows) {
            Map<String, String> c = r.getCells();
            String mid       = v(c, MassUploadHeader.MEASURE_ID);
            String mcode     = v(c, MassUploadHeader.MAPPING_CODE);
            String no        = v(c, MassUploadHeader.TASK_TRACKING_ID);
            String taskStatus = v(c, MassUploadHeader.TASK_STATUS);
            String planStart = v(c, MassUploadHeader.PLAN_START);
            String planEnd   = v(c, MassUploadHeader.PLAN_END);
            String actStart  = v(c, MassUploadHeader.START);
            String actEnd    = v(c, MassUploadHeader.END);
            sb.append(String.format("    row=%-3d measureId=%-8s mapping=%-4s no=%-3s status=%-12s plan=[%s~%s] act=[%s~%s]%n",
                    r.getRowNumber(), mid, mcode, no, taskStatus, planStart, planEnd, actStart, actEnd));
        }

        sb.append("  [Potential] ").append(potentialRows.size()).append(" rows\n");
        for (PotentialUploadRowDto r : potentialRows) {
            Map<String, String> c = r.getCells();
            String mid      = v(c, MassUploadHeader.MEASURE_ID);
            String mcode    = v(c, MassUploadHeader.MAPPING_CODE);
            String accLarge = v(c, MassUploadHeader.ACCOUNT_LARGE);
            String accMedium = v(c, MassUploadHeader.ACCOUNT2);
            String currency = v(c, MassUploadHeader.CURRENCY);
            sb.append(String.format("    row=%-3d measureId=%-8s mapping=%-4s currency=%-5s accountLarge=%s accountMedium=%s%n",
                    r.getRowNumber(), mid, mcode, currency, accLarge, accMedium));
        }

        log.info("{}", sb);
    }

    private static String v(Map<String, String> cells, String header) {
        String val = MassUploadCellUtil.getCellValueByHeader(cells, header);
        return (val != null && !val.isBlank()) ? val.trim() : null;
    }

    /** 행 번호(1-based)와 컬럼명→값 Map으로 시트별 Row DTO 생성 */
    @FunctionalInterface
    private interface RowDtoFactory<T> {
        T create(int rowNum, Map<String, String> cells);
    }
}
