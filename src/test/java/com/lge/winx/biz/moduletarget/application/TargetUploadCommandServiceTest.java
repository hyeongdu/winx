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
import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetCommandPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
    void createTargetUpload_success() throws Exception {
        TargetUploadCreateRequest request = createRequest();

        when(moduleTargetCommandPort.findByModuleIdAndYear(12L, 2026)).thenReturn(Optional.empty());
        when(moduleTargetCommandPort.save(any())).thenAnswer(invocation -> {
            ModuleTarget target = invocation.getArgument(0);
            Field idField = ModuleTarget.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(target, 101L);
            return target;
        });

        Long targetId = targetUploadCommandService.createTargetUpload(request);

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
    }

    @Test
    void createTargetUpload_whenDuplicateExists_throwsException() {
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

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> targetUploadCommandService.createTargetUpload(request));

        assertEquals(BaseErrorCode.MODULE_TARGET_DUPLICATE, ex.getErrorCode());
        verify(moduleTargetCommandPort, never()).save(any());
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
}
