package com.lge.winx.biz.moduletarget.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort.ModuleTargetRow;
import com.lge.winx.biz.syslog.application.port.TargetUploadSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TargetUploadQueryServiceTest {

    @Mock
    private ModuleTargetQueryPort moduleTargetQueryPort;

    @Mock
    private TargetUploadSystemLogUseCase targetUploadSystemLogUseCase;

    @InjectMocks
    private TargetUploadQueryService targetUploadQueryService;

    @Test
    @DisplayName("Target Upload 목록 조회 시 검색 조건에 맞는 목록을 응답한다")
    void getTargetUploadList_returnsItemsBySearchCondition() {
        // Given
        TargetUploadSearchRequest request = new TargetUploadSearchRequest(1L, 12L, 2025, 2026);
        when(moduleTargetQueryPort.findTargetUploadList(1L, 12L, 2025, 2026))
                .thenReturn(List.of(createRow(101L, 12L, "Module A", 2026)));

        // When
        List<TargetUploadItemResponse> result = targetUploadQueryService.getTargetUploadList(request);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getModuleTargetId()).isEqualTo(101L);
        assertThat(result.get(0).getModuleName()).isEqualTo("Module A");
        verify(moduleTargetQueryPort).findTargetUploadList(1L, 12L, 2025, 2026);
    }

    @Test
    @DisplayName("Target Upload 엑셀 조회 시 목록을 응답하고 다운로드 로그를 남긴다")
    void getTargetUploadExcel_returnsItemsAndWritesExcelDownloadLog() {
        // Given
        TargetUploadSearchRequest request = new TargetUploadSearchRequest(1L, null, 2026, 2026);
        when(moduleTargetQueryPort.findTargetUploadList(1L, null, 2026, 2026))
                .thenReturn(List.of(createRow(102L, 13L, "Module B", 2026)));

        // When
        List<TargetUploadItemResponse> result = targetUploadQueryService.getTargetUploadExcel(request);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getModuleTargetId()).isEqualTo(102L);
        verify(moduleTargetQueryPort).findTargetUploadList(1L, null, 2026, 2026);
        verify(targetUploadSystemLogUseCase).save(1L, SystemLogActionTypeCode.EXCEL_DOWNLOAD);
    }

    @Test
    @DisplayName("Target Upload 상세 조회 시 target 상세 정보를 응답한다")
    void getTargetUploadDetail_returnsTargetDetail() {
        // Given
        when(moduleTargetQueryPort.findTargetUploadDetail(1L, 101L))
                .thenReturn(Optional.of(createRow(101L, 12L, "Module A", 2026)));

        // When
        TargetUploadItemResponse result = targetUploadQueryService.getTargetUploadDetail(1L, 101L);

        // Then
        assertThat(result.getModuleTargetId()).isEqualTo(101L);
        assertThat(result.getModuleId()).isEqualTo(12L);
        assertThat(result.getYear()).isEqualTo(2026);
    }

    @Test
    @DisplayName("Target Upload 상세 조회 시 대상이 없으면 예외를 던진다")
    void getTargetUploadDetail_throwsExceptionWhenTargetDoesNotExist() {
        // Given
        when(moduleTargetQueryPort.findTargetUploadDetail(1L, 999L)).thenReturn(Optional.empty());

        // When
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> targetUploadQueryService.getTargetUploadDetail(1L, 999L));

        // Then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.MEASURE_NOT_FOUND);
    }

    private ModuleTargetRow createRow(Long targetId, Long moduleId, String moduleName, Integer year) {
        return new ModuleTargetRow(
                targetId,
                moduleId,
                moduleName,
                year,
                "KRW",
                new BigDecimal("770.00"),
                new BigDecimal("55.00"),
                new BigDecimal("55.00"),
                new BigDecimal("55.00"),
                new BigDecimal("65.00"),
                new BigDecimal("65.00"),
                new BigDecimal("75.00"),
                new BigDecimal("55.00"),
                new BigDecimal("55.00"),
                new BigDecimal("65.00"),
                new BigDecimal("75.00"),
                new BigDecimal("85.00"),
                new BigDecimal("65.00"));
    }
}
