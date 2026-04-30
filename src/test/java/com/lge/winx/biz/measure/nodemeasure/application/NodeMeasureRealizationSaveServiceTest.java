package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveRealizationRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NodeMeasureRealizationSaveServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    private NodeMeasureRealizationSaveService service;

    private MockedStatic<ContextInfoUtil> mockContextInfoUtil;

    private static final Long USER_ID = 1L;
    private static final Long MEASURE_ID = 100L;
    private static final Long BUSINESS_ID = 10L;

    @BeforeEach
    void setUp() {
        mockContextInfoUtil = mockStatic(ContextInfoUtil.class);
        mockContextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);

        service = new NodeMeasureRealizationSaveService(
                nodeMeasureQueryPort,
                nodeMeasureCommandPort,
                userBusinessRoleResolver);
    }

    @AfterEach
    void tearDown() {
        mockContextInfoUtil.close();
    }

    // ── 사전 검증 ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("measure가 존재하지 않으면 MEASURE_NOT_FOUND")
    void saveRealization_measureNotFound_throws() {
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_NOT_FOUND);
    }

    @Test
    @DisplayName("measure가 비활성화 상태이면 MEASURE_NOT_FOUND")
    void saveRealization_inactiveMeasure_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, USER_ID);
        measure.setIsActive(false);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_NOT_FOUND);
    }

    @Test
    @DisplayName("measure 레벨이 IL3/IL4가 아니면 MEASURE_LEVEL_INVALID")
    void saveRealization_invalidLevel_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL2, ComMeasureStatusCode.START, USER_ID);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_LEVEL_INVALID);
    }

    @Test
    @DisplayName("measure 상태가 START가 아니면 MEASURE_STATUS_INVALID")
    void saveRealization_invalidStatus_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.COMPLETED, USER_ID);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_STATUS_INVALID);
    }

    @Test
    @DisplayName("사용자에게 business role이 없으면 MEASURE_EDIT_ACCESS_DENIED")
    void saveRealization_noRole_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, USER_ID);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
    }

    // ── IL3 권한 검증 ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("IL3 + PMO → 저장 성공")
    void saveRealization_il3_pmo_success() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, 999L);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.PMO));

        service.saveRealization(request(MEASURE_ID));

        verify(nodeMeasureCommandPort).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    @Test
    @DisplayName("IL3 + ADMIN → 저장 성공")
    void saveRealization_il3_admin_success() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, 999L);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.ADMIN));

        service.saveRealization(request(MEASURE_ID));

        verify(nodeMeasureCommandPort).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    @Test
    @DisplayName("IL3 + MeasureOwner (userId == measureOwnerId) → 저장 성공")
    void saveRealization_il3_measureOwner_success() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, USER_ID);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MODULE_CONTROLLER));

        service.saveRealization(request(MEASURE_ID));

        verify(nodeMeasureCommandPort).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    @Test
    @DisplayName("IL3 + MeasureOwner가 아니고 PMO/ADMIN도 아니면 MEASURE_EDIT_ACCESS_DENIED")
    void saveRealization_il3_notOwner_notPrivileged_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL3, ComMeasureStatusCode.START, 999L);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MODULE_CONTROLLER));

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);

        verify(nodeMeasureCommandPort, never()).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    // ── IL4 권한 검증 ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("IL4 + PMO → 저장 성공")
    void saveRealization_il4_pmo_success() {
        NodeMeasure measure = measure(MeasureLevelCode.IL4, ComMeasureStatusCode.START, 999L);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.PMO));

        service.saveRealization(request(MEASURE_ID));

        verify(nodeMeasureCommandPort).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    @Test
    @DisplayName("IL4 + ADMIN → 저장 성공")
    void saveRealization_il4_admin_success() {
        NodeMeasure measure = measure(MeasureLevelCode.IL4, ComMeasureStatusCode.START, 999L);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.ADMIN));

        service.saveRealization(request(MEASURE_ID));

        verify(nodeMeasureCommandPort).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    @Test
    @DisplayName("IL4 + MeasureOwner이지만 PMO/ADMIN이 아니면 MEASURE_EDIT_ACCESS_DENIED")
    void saveRealization_il4_measureOwner_notPrivileged_throws() {
        NodeMeasure measure = measure(MeasureLevelCode.IL4, ComMeasureStatusCode.START, USER_ID);
        when(nodeMeasureQueryPort.findById(MEASURE_ID)).thenReturn(Optional.of(measure));
        when(userBusinessRoleResolver.findRole(USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));

        assertThatThrownBy(() -> service.saveRealization(request(MEASURE_ID)))
                .isInstanceOf(CustomApiException.class)
                .extracting(e -> ((CustomApiException) e).getErrorCode())
                .isEqualTo(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);

        verify(nodeMeasureCommandPort, never()).updateRealizationComment(MEASURE_ID, "comment", USER_ID);
    }

    // ── 헬퍼 ───────────────────────────────────────────────────────────────────

    private SaveRealizationRequest request(Long measureId) {
        SaveRealizationRequest req = new SaveRealizationRequest();
        req.setNodeMeasureId(measureId);
        req.setRealizationComment("comment");
        return req;
    }

    private NodeMeasure measure(MeasureLevelCode level, ComMeasureStatusCode status, Long ownerId) {
        NodeMeasure m = new NodeMeasure();
        m.setId(MEASURE_ID);
        m.setNodeBusinessId(BUSINESS_ID);
        m.setIsActive(true);
        m.setMeasureLevelCode(level.getCode());
        m.setMeasureStatusCode(status.getCode());
        m.setMeasureOwnerId(ownerId);
        return m;
    }
}
