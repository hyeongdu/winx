package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureRestoreUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NodeRestoreServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BUSINESS_ID = 10L;
    private static final Long HISTORY_ID = 100L;

    @InjectMocks
    private NodeRestoreService nodeRestoreService;

    @Mock
    private NodeDeleteQueryPort nodeDeleteQueryPort;
    @Mock
    private NodeDeleteHistoryPort nodeDeleteHistoryPort;
    @Mock
    private MeasureRestoreUseCase measureRestoreUseCase;
    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @BeforeEach
    void setUp() {
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(new User()));
        given(userBusinessRoleQueryUseCase.isSystemAdmin(USER_ID)).willReturn(false);
        given(userBusinessRoleQueryUseCase.findRoleCode(USER_ID, BUSINESS_ID))
                .willReturn(Optional.of(Role.PMO.getCode()));
    }

    @Test
    @DisplayName("Module 복구 시 business 직속이고 이름이 중복되지 않으면 복구한다")
    void restoreModuleUnderBusiness_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long moduleId = 50L;
            NodeModule module = mock(NodeModule.class);
            NodeDeleteHistory history = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail detail = mock(NodeDeleteHistoryDetail.class);

            given(module.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(module.getNodeFolderId()).willReturn(null);
            given(module.getName()).willReturn("테스트모듈");
            given(module.getIsActive()).willReturn(false);
            given(history.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(history.getIsRollback()).willReturn(false);
            given(detail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MODULE.code());
            given(detail.getNodeRefId()).willReturn(moduleId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(history));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(detail));
            given(nodeDeleteQueryPort.findModuleById(moduleId)).willReturn(Optional.of(module));
            given(nodeDeleteQueryPort.existsActiveModuleNameByBusinessId(BUSINESS_ID, "테스트모듈", moduleId))
                    .willReturn(false);

            // When Then
            assertThatCode(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID)))
                    .doesNotThrowAnyException();
            verify(module).activate(any(), any());
        }
    }

    @Test
    @DisplayName("Module 복구 시 business 직속에서 이름이 중복되면 예외를 던진다")
    void restoreModuleUnderBusiness_duplicateName_throws() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long moduleId = 50L;
            NodeModule module = mock(NodeModule.class);
            NodeDeleteHistory history = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail detail = mock(NodeDeleteHistoryDetail.class);

            given(module.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(module.getNodeFolderId()).willReturn(null);
            given(module.getName()).willReturn("테스트모듈");
            given(history.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(detail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MODULE.code());
            given(detail.getNodeRefId()).willReturn(moduleId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(history));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(detail));
            given(nodeDeleteQueryPort.findModuleById(moduleId)).willReturn(Optional.of(module));
            given(nodeDeleteQueryPort.existsActiveModuleNameByBusinessId(BUSINESS_ID, "테스트모듈", moduleId))
                    .willReturn(true);

            // When Then
            assertThatThrownBy(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID)))
                    .isInstanceOfSatisfying(CustomApiException.class,
                            exception -> assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME));
        }
    }

    @Test
    @DisplayName("Measure 복구 시 상위 initiative 경로를 먼저 복구한 뒤 measure 복구를 호출한다")
    void restoreMeasure_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            // Given
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long measureId = 90L;
            Long initiativeId = 80L;
            Long workstreamId = 60L;
            Long moduleId = 50L;

            NodeMeasure measure = new NodeMeasure();
            measure.setId(measureId);
            measure.setNodeBusinessId(BUSINESS_ID);
            measure.setNodeInitiativeId(initiativeId);
            measure.setName("테스트매저");

            NodeInitiative initiative = mock(NodeInitiative.class);
            NodeWorkstream workstream = mock(NodeWorkstream.class);
            NodeModule module = mock(NodeModule.class);
            NodeDeleteHistory history = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail detail = mock(NodeDeleteHistoryDetail.class);

            given(initiative.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(initiative.getNodeProjectId()).willReturn(null);
            given(initiative.getNodeWorkstreamId()).willReturn(workstreamId);
            given(initiative.getName()).willReturn("테스트이니셔티브");
            given(initiative.getIsActive()).willReturn(false);
            given(workstream.getNodeModuleId()).willReturn(moduleId);
            given(module.getNodeFolderId()).willReturn(null);
            given(module.getIsActive()).willReturn(false);
            given(history.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(history.getIsRollback()).willReturn(false);
            given(detail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MEASURE.code());
            given(detail.getNodeRefId()).willReturn(measureId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(history));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(detail));
            given(nodeMeasureQueryPort.findById(measureId)).willReturn(Optional.of(measure));
            given(nodeDeleteQueryPort.findInitiativeById(initiativeId)).willReturn(Optional.of(initiative));
            given(nodeDeleteQueryPort.existsActiveInitiativeNameByWorkstreamId(workstreamId, "테스트이니셔티브", initiativeId))
                    .willReturn(false);
            given(nodeDeleteQueryPort.findWorkstreamById(workstreamId)).willReturn(Optional.of(workstream));
            given(nodeDeleteQueryPort.findModuleById(moduleId)).willReturn(Optional.of(module));

            // When Then
            assertThatCode(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID)))
                    .doesNotThrowAnyException();
            verify(measureRestoreUseCase).restore(BUSINESS_ID, measureId);
        }
    }

    private NodeRestoreCommand restoreCommand(Long historyId) {
        return NodeRestoreCommand.builder()
                .businessId(BUSINESS_ID)
                .historyIds(List.of(historyId))
                .build();
    }
}
