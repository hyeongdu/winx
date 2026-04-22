package com.lge.winx.common.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LegalEntitySyncServiceTest {

    @Mock
    private LegalEntityQueryPort legalEntityQueryPort;
    @Mock
    private LegalEntityCommandPort legalEntityCommandPort;

    @InjectMocks
    private LegalEntitySyncService legalEntitySyncService;

    @Test
    @DisplayName("기존 legal entity가 있으면 최신 값으로 동기화한다")
    void sync_updatesExistingLegalEntity() {
        LegalEntity legalEntity = new LegalEntity();
        legalEntity.setCode("LE0012");
        legalEntity.setName("Old Legal");
        legalEntity.setSortOrder(5);

        when(legalEntityQueryPort.findByName("Legal A")).thenReturn(Optional.of(legalEntity));
        when(legalEntityCommandPort.save(any(LegalEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LegalEntity result = legalEntitySyncService.sync("Legal A", "999");

        assertThat(result.getCode()).isEqualTo("LE0012");
        assertThat(result.getName()).isEqualTo("Legal A");
        assertThat(result.getNameEn()).isEqualTo("Legal A");
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getUpdId()).isEqualTo("999");
    }

    @Test
    @DisplayName("기존 legal entity가 없으면 채번해서 신규 생성한다")
    void sync_createsLegalEntityWithGeneratedCode() {
        when(legalEntityQueryPort.findByName("Legal A")).thenReturn(Optional.empty());
        when(legalEntityQueryPort.findTopByCodePrefix("LE")).thenReturn(Optional.empty());
        when(legalEntityCommandPort.save(any(LegalEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LegalEntity result = legalEntitySyncService.sync("Legal A", "999");

        ArgumentCaptor<LegalEntity> captor = ArgumentCaptor.forClass(LegalEntity.class);
        verify(legalEntityCommandPort).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("LE0001");
        assertThat(captor.getValue().getRegId()).isEqualTo("999");
        assertThat(captor.getValue().getUpdId()).isNull();
        assertThat(result.getCode()).isEqualTo("LE0001");
    }

    @Test
    @DisplayName("legal entity 이름이 비어 있으면 예외를 던진다")
    void sync_throwsExceptionWhenNameBlank() {
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> legalEntitySyncService.sync("   ", "999")
        );

        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_LEGAL_ENTITY_MAPPING_NOT_FOUND);
    }
}
