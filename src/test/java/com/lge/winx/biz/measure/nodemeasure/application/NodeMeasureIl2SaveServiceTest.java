package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureIl2SaveServiceTest {

        @Mock
        private NodeMeasureQueryPort nodeMeasureQueryPort;

        @Mock
        private NodeMeasureCommandPort nodeMeasureCommandPort;

        @Mock
        private MeasureHistoryLogSaveUseCase measureHistoryLogSaveUseCase;

        @InjectMocks
        private NodeMeasureIl2SaveService nodeMeasureIl2SaveService;

        @BeforeEach
        void setUpSecurityContext() {
                SecurityContextHolder.getContext()
                                .setAuthentication(new UsernamePasswordAuthenticationToken("tester", null));
        }

        @AfterEach
        void clearSecurityContext() {
                SecurityContextHolder.clearContext();
        }

        @Test
        void save_success_updatesMeasureAndSavesHistoryAndLog() {
                SaveNodeMeasureIl2Request request = createRequest();
                NodeMeasure measure = createMeasure();

                when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

                nodeMeasureIl2SaveService.save(request);

                verify(nodeMeasureCommandPort).updateForIL2(
                                eq(1L),
                                eq(10L),
                                eq("CUST_NEW"),
                                eq("FREQ_NEW"),
                                eq("desc-new"),
                                eq("assumption-new"),
                                anyString());

                verify(measureHistoryLogSaveUseCase).saveMeasureHistory(eq(measure), eq(request), anyString());
        }

        @Test
        void save_fail_whenMeasureLevelIsNotIl2() {
                SaveNodeMeasureIl2Request request = createRequest();
                NodeMeasure measure = createMeasure();
                measure.setMeasureLevelCode(MeasureLevelCode.IL1.getCode());
                when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

                assertThrows(CustomApiException.class, () -> nodeMeasureIl2SaveService.save(request));

                verify(nodeMeasureCommandPort, never()).updateForIL2(
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any());
                verify(measureHistoryLogSaveUseCase, never()).saveMeasureHistory(
                                org.mockito.ArgumentMatchers.any(NodeMeasure.class),
                                org.mockito.ArgumentMatchers.any(SaveNodeMeasureIl2Request.class),
                                org.mockito.ArgumentMatchers.anyString());
        }

        @Test
        void save_fail_whenBusinessMismatch() {
                SaveNodeMeasureIl2Request request = createRequest();
                NodeMeasure measure = createMeasure();
                measure.setNodeBusinessId(999L);
                when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

                assertThrows(CustomApiException.class, () -> nodeMeasureIl2SaveService.save(request));

                verify(nodeMeasureCommandPort, never()).updateForIL2(
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any());
        }

        @Test
        void save_fail_whenMeasureNotFound() {
                SaveNodeMeasureIl2Request request = createRequest();
                when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.empty());

                assertThrows(CustomApiException.class, () -> nodeMeasureIl2SaveService.save(request));

                verify(nodeMeasureCommandPort, never()).updateForIL2(
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.anyLong(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any(),
                                org.mockito.ArgumentMatchers.any());
        }

        private SaveNodeMeasureIl2Request createRequest() {
                SaveNodeMeasureIl2Request request = new SaveNodeMeasureIl2Request();
                request.setBusinessId(1L);
                request.setMeasureId(10L);
                request.setMeasureFrequencyCode("FREQ_NEW");
                request.setMeasureCustomizedCode("CUST_NEW");
                request.setDescription("desc-new");
                request.setAssumptionOfMeasure("assumption-new");
                return request;
        }

        private NodeMeasure createMeasure() {
                NodeMeasure measure = new NodeMeasure();
                measure.setId(10L);
                measure.setNodeBusinessId(1L);
                measure.setTrackingId("M00010");
                measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
                measure.setMeasureTypeCode("TYPE01");
                measure.setMeasureOwnerId(101L);
                measure.setPmoId(201L);
                measure.setModuleControllerId(202L);
                measure.setModuleLeaderId(203L);
                measure.setBoardCoachId(204L);
                measure.setMeasureStatusCode("00");
                measure.setIsActive(true);

                measure.setDescription("desc-old");
                measure.setMeasureFrequencyCode("FREQ_OLD");
                measure.setMeasureCustomizedCode("CUST_OLD");
                measure.setAssumptionOfMeasure("assumption-old");
                return measure;
        }
}
