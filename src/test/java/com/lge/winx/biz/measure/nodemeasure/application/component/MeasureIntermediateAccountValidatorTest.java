package com.lge.winx.biz.measure.nodemeasure.application.component;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MeasureIntermediateAccountValidatorTest {

    @Mock
    private LookUpCodeQueryPort lookUpCodeQueryPort;

    private MeasureIntermediateAccountValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MeasureIntermediateAccountValidator(lookUpCodeQueryPort);
    }

    private static MeasureAccount account(String code, int level) {
        MeasureAccount a = new MeasureAccount();
        a.setCode(code);
        a.setLevel(level);
        return a;
    }

    @Test
    @DisplayName("활성 중계정(level 2) 코드는 통과")
    void validate_level2Active_ok() {
        when(lookUpCodeQueryPort.getActiveMeasureAccount(10L))
                .thenReturn(List.of(account("ACC-1", 2)));
        validator.validate(10L, List.of("ACC-1"));
    }

    @Test
    @DisplayName("대계정(level 1)만 있으면 중계정 아님 → 거부")
    void validate_level1Only_throws() {
        when(lookUpCodeQueryPort.getActiveMeasureAccount(null))
                .thenReturn(List.of(account("PARENT", 1)));
        assertThatThrownBy(() -> validator.validate(null, List.of("PARENT")))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("AC0052는 레벨 검증 생략")
    void validate_othersKpisChild_skipsLevel() {
        when(lookUpCodeQueryPort.getActiveMeasureAccount(1L)).thenReturn(List.of());
        validator.validate(1L, List.of(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode()));
    }

    @Test
    @DisplayName("NOT_APPLICABLE 코드는 사용할 수 없다")
    void validate_notApplicable_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("NOT_APPLICABLE_CHILD 코드는 사용할 수 없다")
    void validate_notApplicableChild_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("OTHERS_KPIS(AC0000) 부모 코드는 사용할 수 없다")
    void validate_othersKpisParent_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }
}
