package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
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

@ExtendWith(MockitoExtension.class)
class NodeRestoreServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long BUSINESS_ID = 10L;
    private static final Long HISTORY_ID = 100L;
    private static final Long PARENT_HISTORY_ID = 200L;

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
    private NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;
    @Mock
    private NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase;

    @BeforeEach
    void setUp() {
        given(userExistenceUseCase.findById(USER_ID)).willReturn(Optional.of(new User()));
    }

    @Test
    @DisplayName("restore business-level module")
    void restoreModuleUnderBusiness_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long moduleId = 50L;
            NodeModule module = mock(NodeModule.class);
            NodeDeleteHistory history = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail detail = mock(NodeDeleteHistoryDetail.class);

            given(module.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(module.getNodeFolderId()).willReturn(null);
            given(module.getName()).willReturn("test-module");
            given(module.getIsActive()).willReturn(false);
            given(history.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(history.getIsRollback()).willReturn(false);
            given(detail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MODULE.code());
            given(detail.getNodeRefId()).willReturn(moduleId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(history));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(detail));
            given(nodeDeleteQueryPort.findModuleById(moduleId)).willReturn(Optional.of(module));
            given(nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(BUSINESS_ID, "test-module", moduleId))
                    .willReturn(false);

            assertThatCode(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID)))
                    .doesNotThrowAnyException();
            verify(module).activate(any(), any());
        }
    }

    @Test
    @DisplayName("restore measure fails when parent history is not selected")
    void restoreMeasure_requiresParentHistory() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long measureId = 90L;
            Long initiativeId = 80L;

            NodeMeasure measure = new NodeMeasure();
            measure.setId(measureId);
            measure.setNodeBusinessId(BUSINESS_ID);
            measure.setNodeInitiativeId(initiativeId);

            NodeInitiative initiative = mock(NodeInitiative.class);
            NodeDeleteHistory history = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail detail = mock(NodeDeleteHistoryDetail.class);

            // given(initiative.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(initiative.getIsActive()).willReturn(false);
            given(initiative.getName()).willReturn("initiative A");
            given(history.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(detail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MEASURE.code());
            given(detail.getNodeRefId()).willReturn(measureId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(history));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(detail));
            given(nodeDeleteHistoryPort.findActiveHistoryId(NodeDeleteTableCode.INITIATIVE.code(), initiativeId))
                    .willReturn(Optional.of(PARENT_HISTORY_ID));
            given(nodeMeasureQueryPort.findById(measureId)).willReturn(Optional.of(measure));
            given(nodeDeleteQueryPort.findInitiativeById(initiativeId)).willReturn(Optional.of(initiative));

            assertThatThrownBy(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID)))
                    .isInstanceOfSatisfying(CustomApiException.class, exception -> {
                        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.NODE_RESTORE_PARENT_HISTORY_REQUIRED);
                        assertThat(exception.getMessage()).contains("initiative A");
                        assertThat(exception.getMessage()).contains("historyId: 200");
                    });
        }
    }

    @Test
    @DisplayName("restore measure succeeds when parent history is selected together")
    void restoreMeasure_withParentHistory_success() {
        try (MockedStatic<ContextInfoUtil> contextInfoUtil = mockStatic(ContextInfoUtil.class)) {
            contextInfoUtil.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(USER_ID);
            Long measureId = 90L;
            Long initiativeId = 80L;
            Long workstreamId = 60L;

            NodeMeasure measure = new NodeMeasure();
            measure.setId(measureId);
            measure.setNodeBusinessId(BUSINESS_ID);
            measure.setNodeInitiativeId(initiativeId);

            NodeInitiative initiative = mock(NodeInitiative.class);
            NodeWorkstream workstream = mock(NodeWorkstream.class);
            NodeDeleteHistory measureHistory = mock(NodeDeleteHistory.class);
            NodeDeleteHistory initiativeHistory = mock(NodeDeleteHistory.class);
            NodeDeleteHistoryDetail measureDetail = mock(NodeDeleteHistoryDetail.class);
            NodeDeleteHistoryDetail initiativeDetail = mock(NodeDeleteHistoryDetail.class);

            given(initiative.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(initiative.getNodeProjectId()).willReturn(null);
            given(initiative.getNodeWorkstreamId()).willReturn(workstreamId);
            given(initiative.getName()).willReturn("initiative A");
            given(initiative.getIsActive()).willReturn(false);
            given(workstream.getIsActive()).willReturn(true);
            given(measureHistory.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(measureHistory.getIsRollback()).willReturn(false);
            given(initiativeHistory.getNodeBusinessId()).willReturn(BUSINESS_ID);
            given(initiativeHistory.getIsRollback()).willReturn(false);
            given(measureDetail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.MEASURE.code());
            given(measureDetail.getNodeRefId()).willReturn(measureId);
            given(initiativeDetail.getNodeDeleteTableCode()).willReturn(NodeDeleteTableCode.INITIATIVE.code());
            given(initiativeDetail.getNodeRefId()).willReturn(initiativeId);
            given(nodeDeleteHistoryPort.findHistoryById(HISTORY_ID)).willReturn(Optional.of(measureHistory));
            given(nodeDeleteHistoryPort.findHistoryById(PARENT_HISTORY_ID)).willReturn(Optional.of(initiativeHistory));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(HISTORY_ID)).willReturn(List.of(measureDetail));
            given(nodeDeleteHistoryPort.findDetailsByHistoryId(PARENT_HISTORY_ID)).willReturn(List.of(initiativeDetail));
            given(nodeMeasureQueryPort.findById(measureId)).willReturn(Optional.of(measure));
            given(nodeDeleteQueryPort.findInitiativeById(initiativeId)).willReturn(Optional.of(initiative));
            given(nodeDeleteQueryPort.findWorkstreamById(workstreamId)).willReturn(Optional.of(workstream));
            given(nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(workstreamId, "initiative A", initiativeId))
                    .willReturn(false);

            assertThatCode(() -> nodeRestoreService.restore(restoreCommand(HISTORY_ID, PARENT_HISTORY_ID)))
                    .doesNotThrowAnyException();
            verify(initiative).activate(any(), any());
            verify(measureRestoreUseCase).restore(BUSINESS_ID, measureId);
        }
    }

    private NodeRestoreCommand restoreCommand(Long... historyIds) {
        return NodeRestoreCommand.builder()
                .businessId(BUSINESS_ID)
                .historyIds(List.of(historyIds))
                .build();
    }
}
