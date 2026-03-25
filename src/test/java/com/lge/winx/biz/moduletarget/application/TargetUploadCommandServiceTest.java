package com.lge.winx.biz.moduletarget.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadCreateRequest;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadUpdateRequest;
import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetCommandPort;
import com.lge.winx.biz.syslog.application.port.TargetUploadSystemLogUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class TargetUploadCommandServiceTest {

    @Mock
    private ModuleTargetCommandPort moduleTargetCommandPort;

    @Mock
    private TargetUploadSystemLogUseCase targetUploadSystemLogUseCase;

    @InjectMocks
    private TargetUploadCommandService targetUploadCommandService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("100", null));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Target Upload 생성 시 신규 target을 저장하고 생성 로그를 남긴다")
    void createTargetUpload_savesTargetAndWritesCreateLog() throws Exception {
        // Given
        TargetUploadCreateRequest request = createRequest();

        when(moduleTargetCommandPort.findByModuleIdAndYear(12L, 2026)).thenReturn(Optional.empty());
        when(moduleTargetCommandPort.save(any())).thenAnswer(invocation -> {
            ModuleTarget target = invocation.getArgument(0);
            Field idField = ModuleTarget.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(target, 101L);
            return target;
        });

        // When
        Long targetId = targetUploadCommandService.createTargetUpload(request);

        // Then
        assertEquals(101L, targetId);

        ArgumentCaptor<ModuleTarget> captor = ArgumentCaptor.forClass(ModuleTarget.class);
        verify(moduleTargetCommandPort).save(captor.capture());

        ModuleTarget saved = captor.getValue();
        assertEquals(12L, saved.getNodeModuleId());
        assertEquals(1L, saved.getNodeBusinessId());
        assertEquals(2026, saved.getYear());
        assertEquals("KRW", saved.getCurrencyCode());
        assertEquals(new BigDecimal("770.00"), saved.getTotalAmount());
        assertEquals(new BigDecimal("55.00"), saved.getAmountJan());
        assertEquals(new BigDecimal("65.00"), saved.getAmountDec());
        assertEquals(Boolean.TRUE, saved.getIsActive());
        assertEquals("100", saved.getRegId());
        assertNotNull(saved.getRegDtm());
        assertNull(saved.getUpdId());
        assertNull(saved.getUpdDtm());
        verify(targetUploadSystemLogUseCase).save(1L, SystemLogActionTypeCode.CREATE);
    }

    @Test
    @DisplayName("Target Upload 생성 시 동일 module year가 존재하면 예외를 던진다")
    void createTargetUpload_throwsExceptionWhenDuplicateExists() {
        // Given
        TargetUploadCreateRequest request = createRequest();
        ModuleTarget existing = ModuleTarget.create(
                12L,
                1L,
                2026,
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
                new BigDecimal("65.00"),
                "100",
                java.time.LocalDateTime.now());

        when(moduleTargetCommandPort.findByModuleIdAndYear(12L, 2026)).thenReturn(Optional.of(existing));

        // When
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> targetUploadCommandService.createTargetUpload(request));

        // Then
        assertEquals(BaseErrorCode.MODULE_TARGET_DUPLICATE, ex.getErrorCode());
        verify(moduleTargetCommandPort, never()).save(any());
        verify(targetUploadSystemLogUseCase, never()).save(any(), any());
    }

    @Test
    @DisplayName("Target Upload 수정 시 target 값을 갱신하고 수정 로그를 남긴다")
    void updateTargetUpload_updatesTargetAndWritesUpdateLog() {
        // Given
        TargetUploadUpdateRequest request = createUpdateRequest();
        ModuleTarget target = ModuleTarget.create(
                12L,
                1L,
                2026,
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
                new BigDecimal("65.00"),
                "100",
                LocalDateTime.now());
        when(moduleTargetCommandPort.findById(101L)).thenReturn(Optional.of(target));

        // When
        targetUploadCommandService.updateTargetUpload(101L, request);

        // Then
        assertEquals("USD", target.getCurrencyCode());
        assertEquals(new BigDecimal("880.00"), target.getTotalAmount());
        assertEquals(new BigDecimal("71.00"), target.getAmountJan());
        assertEquals(new BigDecimal("82.00"), target.getAmountDec());
        assertEquals("100", target.getUpdId());
        assertNotNull(target.getUpdDtm());
        verify(moduleTargetCommandPort).save(target);
        verify(targetUploadSystemLogUseCase).save(1L, SystemLogActionTypeCode.UPDATE);
    }

    @Test
    @DisplayName("Target Upload 수정 시 대상이 없으면 예외를 던진다")
    void updateTargetUpload_throwsExceptionWhenTargetDoesNotExist() {
        // Given
        TargetUploadUpdateRequest request = createUpdateRequest();
        when(moduleTargetCommandPort.findById(999L)).thenReturn(Optional.empty());

        // When
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> targetUploadCommandService.updateTargetUpload(999L, request));

        // Then
        assertEquals(BaseErrorCode.MODULE_TARGET_NOT_FOUND, ex.getErrorCode());
        verify(moduleTargetCommandPort, never()).save(any());
        verify(targetUploadSystemLogUseCase, never()).save(any(), any());
    }

    private TargetUploadCreateRequest createRequest() {
        return new TargetUploadCreateRequest(
                1L,
                12L,
                2026,
                CurrencyCode.KRW,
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

    private TargetUploadUpdateRequest createUpdateRequest() {
        return new TargetUploadUpdateRequest(
                1L,
                CurrencyCode.USD,
                new BigDecimal("880.00"),
                new BigDecimal("71.00"),
                new BigDecimal("72.00"),
                new BigDecimal("73.00"),
                new BigDecimal("74.00"),
                new BigDecimal("75.00"),
                new BigDecimal("76.00"),
                new BigDecimal("77.00"),
                new BigDecimal("78.00"),
                new BigDecimal("79.00"),
                new BigDecimal("80.00"),
                new BigDecimal("81.00"),
                new BigDecimal("82.00"));
    }
}
