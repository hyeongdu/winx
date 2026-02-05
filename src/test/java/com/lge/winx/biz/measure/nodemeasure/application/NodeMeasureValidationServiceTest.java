package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class NodeMeasureValidationServiceTest {

    @InjectMocks
    private NodeMeasureValidationService service;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Test
    @DisplayName("Validate successfully when all required fields are present")
    void validateCompleteness_Success() {
        // given
        Long id = 1L;
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setId(id);
        nodeMeasure.setName("Valid Measure");
        nodeMeasure.setMeasureLevelCode("00");
        nodeMeasure.setMeasureTypeCode("Type A");
        nodeMeasure.setNodeInitiativeId(100L); // Hierarchy
        nodeMeasure.setMeasureLegalEntityCode("LE-001");
        nodeMeasure.setMeasureCostCenterCode("CC-001");
        nodeMeasure.setMeasureStatusCode("Active");
        nodeMeasure.setMeasureOwnerId(50L);
        nodeMeasure.setStartYear(2025);
        nodeMeasure.setEndYear(2026);

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));

        // when
        NodeMeasure result = service.validateCompleteness(id, "00");

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(id);

        System.out.println(result);
    }

    @Test
    @DisplayName("Throw exception when required fields are missing")
    void validateCompleteness_Fail_MissingFields() {
        // given
        Long id = 1L;
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setId(id);
        nodeMeasure.setName("Valid Measure");
        nodeMeasure.setMeasureLevelCode("00");
        // Missing Type, Initiative, LegalEntity, Owner, Period...

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining("Measure Type")
                .hasMessageContaining("Initiative")
                .hasMessageContaining("Legal Entity")
                .hasMessageContaining("Measure Owner");

        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .extracting("errorCode")
                .isEqualTo(BaseErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("Throw exception when NodeMeasure is not found")
    void validateCompleteness_Fail_NotFound() {
        // given
        Long id = 999L;
        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .isInstanceOf(CustomApiException.class)
                .extracting("errorCode")
                .isEqualTo(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
    }
}
