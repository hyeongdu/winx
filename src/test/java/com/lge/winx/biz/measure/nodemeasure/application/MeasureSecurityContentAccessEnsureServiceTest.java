package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MeasureSecurityContentAccessEnsureServiceTest {

    @Mock
    private MeasureSecurityAccessEvaluator evaluator;

    @InjectMocks
    private MeasureSecurityContentAccessEnsureService service;

    private MockedStatic<ContextInfoUtil> contextInfoUtil;

    @BeforeEach
    void openContextMock() {
        contextInfoUtil = org.mockito.Mockito.mockStatic(ContextInfoUtil.class);
    }

    @AfterEach
    void closeContextMock() {
        contextInfoUtil.close();
    }

    @Test
    void delegatesToEvaluator_withContextUserId() {
        contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(42L);
        when(evaluator.evaluate(eq(10L), eq(1L), eq(42L)))
                .thenReturn(new MeasureSecurityAccessSnapshot(true, false));

        assertThatThrownBy(() -> service.ensureCurrentUserMayViewMeasureData(10L, 1L))
                .isInstanceOfSatisfying(CustomApiException.class, ex -> assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.ACCESS_DENIED));

        verify(evaluator).evaluate(10L, 1L, 42L);
    }
}
