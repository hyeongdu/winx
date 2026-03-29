package com.lge.winx.biz.measure.nodemeasure.application.component;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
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
    @DisplayName("OH Measure 헤더: NOT_APPLICABLE_CHILD(AC0007)는 활성 lookup에 있으면 허용(level 무관)")
    void validateMeasureOhAccountCode_notApplicableChild_ok() {
        String c = MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode();
        when(lookUpCodeQueryPort.getActiveMeasureAccount(10L))
                .thenReturn(List.of(account(c, 1)));
        validator.validateMeasureOhAccountCode(10L, c);
    }

    @Test
    @DisplayName("OH Measure 헤더: NOT_APPLICABLE도 활성 lookup에 있으면 허용")
    void validateMeasureOhAccountCode_notApplicableParent_ok() {
        String c = MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode();
        when(lookUpCodeQueryPort.getActiveMeasureAccount(10L))
                .thenReturn(List.of(account(c, 1)));
        validator.validateMeasureOhAccountCode(10L, c);
    }

    @Test
    @DisplayName("OH Measure 헤더: lookup에 없는 NA 코드는 거부")
    void validateMeasureOhAccountCode_notApplicable_notInLookup_throws() {
        when(lookUpCodeQueryPort.getActiveMeasureAccount(10L)).thenReturn(List.of());
        assertThatThrownBy(() -> validator.validateMeasureOhAccountCode(
                        10L, MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode()))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("OH Measure 헤더: OTHERS_KPIS 부모(AC0000)는 거부")
    void validateMeasureOhAccountCode_othersKpisParent_throws() {
        assertThatThrownBy(() -> validator.validateMeasureOhAccountCode(
                        1L, MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode()))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("Potential Plan: AC0052 외 동일 코드 두 줄이면 DUPLICATE")
    void assertNoDuplicatePotentialPlanAccounts_duplicateCode_throws() {
        assertThatThrownBy(() -> validator.assertNoDuplicatePotentialPlanAccounts(List.of(
                        new PotentialPlanAccountCheckRow("ACC-1", null),
                        new PotentialPlanAccountCheckRow("ACC-1", null))))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
    }

    @Test
    @DisplayName("Potential Plan: AC0052는 서로 다른 이름이면 동일 코드 여러 줄 허용")
    void assertNoDuplicatePotentialPlanAccounts_othersKpisChild_distinctNames_ok() {
        String c = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        validator.assertNoDuplicatePotentialPlanAccounts(
                List.of(new PotentialPlanAccountCheckRow(c, "A"), new PotentialPlanAccountCheckRow(c, "B")));
    }

    @Test
    @DisplayName("Potential Plan: AC0052 동일 이름(trim 동치)이면 DUPLICATE")
    void assertNoDuplicatePotentialPlanAccounts_othersKpisChild_sameName_throws() {
        String c = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        assertThatThrownBy(() -> validator.assertNoDuplicatePotentialPlanAccounts(
                        List.of(new PotentialPlanAccountCheckRow(c, "  동일  "), new PotentialPlanAccountCheckRow(c, "동일"))))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
    }

    @Test
    @DisplayName("Potential Plan: AC0052 이름 둘 다 비어 있으면 DUPLICATE")
    void assertNoDuplicatePotentialPlanAccounts_othersKpisChild_blankNames_throws() {
        String c = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        assertThatThrownBy(() -> validator.assertNoDuplicatePotentialPlanAccounts(
                        List.of(new PotentialPlanAccountCheckRow(c, null), new PotentialPlanAccountCheckRow(c, "  "))))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
    }

    @Test
    @DisplayName("validate는 코드 목록만 보고, 동일 코드가 여러 번 있어도 통과(실행 저장은 연도별 중복은 별도 검사)")
    void validate_allowsDuplicateCodeInIterable() {
        when(lookUpCodeQueryPort.getActiveMeasureAccount(10L))
                .thenReturn(List.of(account("ACC-1", 2)));
        validator.validate(10L, List.of("ACC-1", "ACC-1"));
    }

    @Test
    @DisplayName("실행 Potential: 같은 연도·같은 measureAccountCode 두 줄이면 DUPLICATE")
    void assertNoDuplicatePotentialExecutionRowsPerYear_sameCodeSameYear_throws() {
        SavePotentialExecutionItemRequest a = new SavePotentialExecutionItemRequest();
        a.setMeasureAccountCode("ACC-1");
        a.setYear(2024);
        SavePotentialExecutionItemRequest b = new SavePotentialExecutionItemRequest();
        b.setMeasureAccountCode("ACC-1");
        b.setYear(2024);
        assertThatThrownBy(() -> validator.assertNoDuplicatePotentialExecutionRowsPerYear(List.of(a, b)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
    }

    @Test
    @DisplayName("실행 Potential: 같은 코드라도 연도가 다르면 허용")
    void assertNoDuplicatePotentialExecutionRowsPerYear_sameCodeDiffYear_ok() {
        SavePotentialExecutionItemRequest a = new SavePotentialExecutionItemRequest();
        a.setMeasureAccountCode("ACC-1");
        a.setYear(2024);
        SavePotentialExecutionItemRequest b = new SavePotentialExecutionItemRequest();
        b.setMeasureAccountCode("ACC-1");
        b.setYear(2025);
        validator.assertNoDuplicatePotentialExecutionRowsPerYear(List.of(a, b));
    }

    @Test
    @DisplayName("실행 Potential: AC0052는 같은 연도에 이름이 다르면 허용")
    void assertNoDuplicatePotentialExecutionRowsPerYear_othersKpisChild_distinctNames_ok() {
        String c = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        SavePotentialExecutionItemRequest a = new SavePotentialExecutionItemRequest();
        a.setMeasureAccountCode(c);
        a.setMeasureAccountName("KPI-A");
        a.setYear(2024);
        SavePotentialExecutionItemRequest b = new SavePotentialExecutionItemRequest();
        b.setMeasureAccountCode(c);
        b.setMeasureAccountName("KPI-B");
        b.setYear(2024);
        validator.assertNoDuplicatePotentialExecutionRowsPerYear(List.of(a, b));
    }

    @Test
    @DisplayName("실행 Potential: AC0052 같은 연도·같은 이름(trim 동치)이면 DUPLICATE")
    void assertNoDuplicatePotentialExecutionRowsPerYear_othersKpisChild_sameName_throws() {
        String c = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        SavePotentialExecutionItemRequest a = new SavePotentialExecutionItemRequest();
        a.setMeasureAccountCode(c);
        a.setMeasureAccountName("  동일  ");
        a.setYear(2024);
        SavePotentialExecutionItemRequest b = new SavePotentialExecutionItemRequest();
        b.setMeasureAccountCode(c);
        b.setMeasureAccountName("동일");
        b.setYear(2024);
        assertThatThrownBy(() -> validator.assertNoDuplicatePotentialExecutionRowsPerYear(List.of(a, b)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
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
    @DisplayName("Potential/실행용 validate: NOT_APPLICABLE 코드는 사용할 수 없다")
    void validate_notApplicable_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("Potential/실행용 validate: NOT_APPLICABLE_CHILD 코드는 사용할 수 없다")
    void validate_notApplicableChild_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }

    @Test
    @DisplayName("Potential/실행용 validate: OTHERS_KPIS(AC0000) 부모 코드는 사용할 수 없다")
    void validate_othersKpisParent_throws() {
        assertThatThrownBy(() -> validator.validate(
                        1L, List.of(MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode())))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID);
    }
}
