package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.MeasureLevelValidationService;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeasureLevelValidationServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @InjectMocks
    private MeasureLevelValidationService measureLevelValidationService;

    @Test
    void validate_throwsWhenMissingParams() {
        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(null, 1L, MeasureLevelCode.IL1));
        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(1L, null, MeasureLevelCode.IL1));
        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(1L, 1L, null));
    }

    @Test
    void validate_il1_success() {
        NodeMeasure measure = createValidMeasure();
        InitiativeContextDto context = new InitiativeContextDto();
        context.setInitiativeId(999L);

        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        when(tempInitiativeContextQueryUseCase.getTempContext(1L)).thenReturn(context);

        measureLevelValidationService.validate(1L, 1L, MeasureLevelCode.IL1);
    }

    @Test
    void validate_il1_throwsWhenTempContextNull() {
        NodeMeasure measure = createValidMeasure();

        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        when(tempInitiativeContextQueryUseCase.getTempContext(1L)).thenReturn(null);

        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(1L, 1L, MeasureLevelCode.IL1));
    }

    @Test
    void validate_il1_throwsWhenStatusMismatch() {
        NodeMeasure measure = createValidMeasure();
        measure.setMeasureStatusCode(ComMeasureStatusCode.COMPLETED.getCode());

        InitiativeContextDto context = new InitiativeContextDto();
        context.setInitiativeId(999L);

        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        when(tempInitiativeContextQueryUseCase.getTempContext(1L)).thenReturn(context);

        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(1L, 1L, MeasureLevelCode.IL1));
    }

    @Test
    void validate_il1_throwsWhenRequiredStaffingMissing() {
        NodeMeasure measure = createValidMeasure();
        measure.setPmoId(null);

        InitiativeContextDto context = new InitiativeContextDto();
        context.setInitiativeId(999L);

        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        when(tempInitiativeContextQueryUseCase.getTempContext(1L)).thenReturn(context);

        assertThrows(CustomApiException.class,
                () -> measureLevelValidationService.validate(1L, 1L, MeasureLevelCode.IL1));
    }

    private NodeMeasure createValidMeasure() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setNodeBusinessId(1L);
        measure.setNodeInitiativeId(100L);
        measure.setMeasureLevelCode(MeasureLevelCode.IL0.getCode());
        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
        measure.setName("Measure A");
        measure.setMeasureTypeCode("MT01");
        measure.setMeasureLegalEntityCode("LE01");
        measure.setMeasureCostCenterCode("CC01");
        measure.setMeasureOwnerId(10L);
        measure.setPmoId(11L);
        measure.setModuleLeaderId(12L);
        measure.setModuleControllerId(13L);
        measure.setBoardCoachId(14L);
        measure.setStartYear(2024);
        measure.setEndYear(2025);
        return measure;
    }
}
