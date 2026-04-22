package com.lge.winx.common.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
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
class PositionSyncServiceTest {

    @Mock
    private PositionQueryPort positionQueryPort;
    @Mock
    private PositionCommandPort positionCommandPort;

    @InjectMocks
    private PositionSyncService positionSyncService;

    @Test
    @DisplayName("기존 position이 있으면 최신 값으로 동기화한다")
    void sync_updatesExistingPosition() {
        Position position = new Position();
        position.setCode("P000123");
        position.setName("Old Position");
        position.setSortOrder(8);

        when(positionQueryPort.findByName("Manager")).thenReturn(Optional.of(position));
        when(positionCommandPort.save(any(Position.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Position result = positionSyncService.sync("Manager", "Manager EN", "999");

        assertThat(result.getCode()).isEqualTo("P000123");
        assertThat(result.getName()).isEqualTo("Manager");
        assertThat(result.getNameEn()).isEqualTo("Manager EN");
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getUpdId()).isEqualTo("999");
    }

    @Test
    @DisplayName("기존 position이 없으면 채번해서 신규 생성한다")
    void sync_createsPositionWithGeneratedCode() {
        when(positionQueryPort.findByName("Manager")).thenReturn(Optional.empty());
        when(positionQueryPort.findTopByCodePrefix("P")).thenReturn(Optional.empty());
        when(positionCommandPort.save(any(Position.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Position result = positionSyncService.sync("Manager", "Manager EN", "999");

        ArgumentCaptor<Position> captor = ArgumentCaptor.forClass(Position.class);
        verify(positionCommandPort).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("P000001");
        assertThat(captor.getValue().getRegId()).isEqualTo("999");
        assertThat(captor.getValue().getUpdId()).isNull();
        assertThat(result.getCode()).isEqualTo("P000001");
    }

    @Test
    @DisplayName("position 이름이 비어 있으면 예외를 던진다")
    void sync_throwsExceptionWhenNameBlank() {
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> positionSyncService.sync("   ", "Manager EN", "999")
        );

        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_POSITION_MAPPING_NOT_FOUND);
    }
}
