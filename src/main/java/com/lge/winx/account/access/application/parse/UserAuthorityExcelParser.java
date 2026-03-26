package com.lge.winx.account.access.application.parse;

import com.lge.winx.account.access.application.dto.UserAuthorityExcelUploadRow;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UserAuthorityExcelParser {

    private static final List<String> BUSINESS_HEADERS = List.of("사업명", "사업", "business name", "business");
    private static final List<String> EMAIL_HEADERS = List.of("email", "e-mail", "mail", "이메일");
    private static final List<String> ROLE_HEADERS = List.of("role code", "role", "권한", "역할", "역할코드");
    private static final List<String> REMARK_HEADERS = List.of("remarks", "remark", "비고");

    private final DataFormatter formatter = new DataFormatter(Locale.US);

    public List<UserAuthorityExcelUploadRow> parse(InputStream inputStream) {
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Excel sheet is required.");
            }

            Sheet sheet = workbook.getSheetAt(0);
            int headerRowIndex = findHeaderRowIndex(sheet);
            Row headerRow = sheet.getRow(headerRowIndex);
            Map<String, Integer> headerMap = buildHeaderMap(headerRow);

            Integer businessCol = findRequiredColumn(headerMap, BUSINESS_HEADERS, "businessName");
            Integer emailCol = findRequiredColumn(headerMap, EMAIL_HEADERS, "email");
            Integer roleCol = findRequiredColumn(headerMap, ROLE_HEADERS, "roleCode");
            Integer remarkCol = findOptionalColumn(headerMap, REMARK_HEADERS);

            List<UserAuthorityExcelUploadRow> rows = new ArrayList<>();
            for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isBlankRow(row)) {
                    continue;
                }
                rows.add(new UserAuthorityExcelUploadRow(
                        i + 1,
                        trimToNull(readCell(row.getCell(businessCol))),
                        trimToNull(readCell(row.getCell(emailCol))),
                        trimToNull(readCell(row.getCell(roleCol))),
                        remarkCol == null ? null : trimToNull(readCell(row.getCell(remarkCol)))
                ));
            }
            return rows;
        } catch (CustomApiException e) {
            throw e;
        } catch (Exception e) {
            log.warn("===> [UserAuthorityExcelParser] invalid excel file.", e);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Invalid excel file.");
        }
    }

    private int findHeaderRowIndex(Sheet sheet) {
        for (int i = 0; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null && !isBlankRow(row)) {
                return i;
            }
        }
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Excel header row is required.");
    }

    private Map<String, Integer> buildHeaderMap(Row headerRow) {
        Map<String, Integer> result = new HashMap<>();
        short lastCellNum = headerRow.getLastCellNum();
        for (int i = 0; i < lastCellNum; i++) {
            String header = normalizeHeader(readCell(headerRow.getCell(i)));
            if (header != null) {
                result.put(header, i);
            }
        }
        return result;
    }

    private Integer findRequiredColumn(Map<String, Integer> headerMap, List<String> candidates, String fieldName) {
        Integer index = findOptionalColumn(headerMap, candidates);
        if (index == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Missing excel header: " + fieldName);
        }
        return index;
    }

    private Integer findOptionalColumn(Map<String, Integer> headerMap, List<String> candidates) {
        for (String candidate : candidates) {
            Integer index = headerMap.get(normalizeHeader(candidate));
            if (index != null) {
                return index;
            }
        }
        return null;
    }

    private boolean isBlankRow(Row row) {
        short lastCellNum = row.getLastCellNum();
        for (int i = 0; i < lastCellNum; i++) {
            if (trimToNull(readCell(row.getCell(i))) != null) {
                return false;
            }
        }
        return true;
    }

    private String readCell(Cell cell) {
        return cell == null ? "" : formatter.formatCellValue(cell);
    }

    private String normalizeHeader(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
