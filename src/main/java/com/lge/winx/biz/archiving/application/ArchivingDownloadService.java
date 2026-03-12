package com.lge.winx.biz.archiving.application;

import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingDownloadUseCase;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Archive 엑셀 다운로드 Service.
 *
 * <p>DB 테이블 구성 전 임시 하드코딩 데이터로 엑셀 파일을 생성한다.
 * 실제 DB 연동 시 하드코딩 데이터 제거 후 Repository 조회로 교체할 것.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArchivingDownloadService implements ArchivingDownloadUseCase {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // TODO: DB 테이블 생성 후 archivingId 기반 실제 조회 로직으로 교체
    private static final List<ArchivingListResponse> MOCK_DATA = List.of(
            new ArchivingListResponse(1L, "2024년 1월 마감 Archive", LocalDateTime.of(2024, 2, 1, 10, 30, 0), "홍길동"),
            new ArchivingListResponse(2L, "2024년 2월 마감 Archive", LocalDateTime.of(2024, 3, 1, 9, 15, 0), "김철수"),
            new ArchivingListResponse(3L, "2024년 3월 마감 Archive", LocalDateTime.of(2024, 4, 1, 11, 20, 0), "이영희")
    );

    @Override
    public byte[] downloadArchiving(Long archivingId) {
        log.info("Archive 엑셀 다운로드 요청 - archivingId: {}", archivingId);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            XSSFSheet sheet = workbook.createSheet("Archive 목록");

            // 헤더 행 생성
            XSSFRow headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("번호");
            headerRow.createCell(1).setCellValue("Archive 이름");
            headerRow.createCell(2).setCellValue("생성일시");
            headerRow.createCell(3).setCellValue("생성자");

            // 데이터 행 생성 (TODO: archivingId에 해당하는 실제 데이터 조회로 교체)
            int rowIndex = 1;
            for (ArchivingListResponse item : MOCK_DATA) {
                XSSFRow dataRow = sheet.createRow(rowIndex++);
                dataRow.createCell(0).setCellValue(item.getId());
                dataRow.createCell(1).setCellValue(item.getArchiveName());
                dataRow.createCell(2).setCellValue(
                        item.getCreatedAt() != null ? item.getCreatedAt().format(DATETIME_FORMATTER) : "");
                dataRow.createCell(3).setCellValue(item.getCreatedBy());
            }

            // 컬럼 너비 자동 조정
            for (int i = 0; i < 4; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();

        } catch (IOException e) {
            log.error("Archive 엑셀 파일 생성 중 오류 발생 - archivingId: {}", archivingId, e);
            throw new RuntimeException("엑셀 파일 생성에 실패했습니다.", e);
        }
    }
}
