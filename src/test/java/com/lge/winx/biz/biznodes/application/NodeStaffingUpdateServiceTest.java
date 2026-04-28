package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStaffingUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeStaffingUpdateServiceTest {

    @Mock
    private NodeStaffingUpdatePort nodeStaffingUpdatePort;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private CandidateQueryUseCase candidateQueryUseCase;

    private NodeStaffingPolicyValidator nodeStaffingPolicyValidator;

    @Mock
    private MeasureStaffingUseCase measureStaffingUseCase;

    @Mock
    private NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase;

    private NodeStaffingUpdateService nodeStaffingUpdateService;

    @BeforeEach
    void setUp() {
        nodeStaffingPolicyValidator = org.mockito.Mockito.spy(new NodeStaffingPolicyValidator(candidateQueryUseCase));
        nodeStaffingUpdateService = new NodeStaffingUpdateService(
                nodeStaffingUpdatePort,
                userExistenceUseCase,
                nodeStaffingPolicyValidator,
                measureStaffingUseCase,
                nodeStaffingSubtreeUseCase
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("MODULE staffing 수정 성공")
    void updateStaffing_module_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeModule module = mock(NodeModule.class);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findModuleById(10L)).thenReturn(Optional.of(module));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(module).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq("999"), any()
        );
        verify(measureStaffingUseCase, never()).updateStaffing(any(), any(), any(), any(), any(), any(), any());
        verify(nodeStaffingSubtreeUseCase).syncStaffingToSubtree(argThat(t -> subtreeContextMatches(
                t, NodeType.MODULE, 10L, 1L, 11L, 12L, 13L, 14L, "999")));
    }


    @Test
    @DisplayName("MODULE staffing 변경이 없을 때")
    void updateStaffing_skipsWhenModuleStaffingUnchanged() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeModule module = mock(NodeModule.class);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getPmoId()).thenReturn(11L);
        when(module.getModuleLeaderId()).thenReturn(12L);
        when(module.getModuleControllerId()).thenReturn(13L);
        when(module.getBoardCoachId()).thenReturn(14L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findModuleById(10L)).thenReturn(Optional.of(module));

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(candidateQueryUseCase, never()).isEligibleForStaffing(any(), any(), any());
        verify(module, never()).changeStaffing(any(), any(), any(), any(), any(), any());
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("WORKSTREAM staffing 수정 성공")
    void updateStaffing_workstream_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                40L,
                NodeType.WORKSTREAM,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeWorkstream workstream = mock(NodeWorkstream.class);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getIsAuthInheritanceDetached()).thenReturn(true);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findWorkstreamById(40L)).thenReturn(Optional.of(workstream));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(workstream).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq(true), eq("999"), any()
        );
        verify(nodeStaffingSubtreeUseCase).syncStaffingToSubtree(argThat(t -> subtreeContextMatches(
                t, NodeType.WORKSTREAM, 40L, 1L, 11L, 12L, 13L, 14L, "999")));
    }

    @Test
    @DisplayName("PROJECT staffing 수정 성공")
    void updateStaffing_project_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                30L,
                NodeType.PROJECT,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeProject project = mock(NodeProject.class);
        when(project.getIsTmp()).thenReturn(false);
        when(project.getNodeBusinessId()).thenReturn(1L);
        when(project.getIsAuthInheritanceDetached()).thenReturn(true);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findProjectById(30L)).thenReturn(Optional.of(project));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(project).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq(true), eq("999"), any()
        );
        verify(nodeStaffingSubtreeUseCase).syncStaffingToSubtree(argThat(t -> subtreeContextMatches(
                t, NodeType.PROJECT, 30L, 1L, 11L, 12L, 13L, 14L, "999")));
    }

    @Test
    @DisplayName("INITIATIVE staffing 수정 성공")
    void updateStaffing_initiative_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                50L,
                NodeType.INITIATIVE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeInitiative initiative = mock(NodeInitiative.class);
        when(initiative.getIsTmp()).thenReturn(false);
        when(initiative.getNodeBusinessId()).thenReturn(1L);
        when(initiative.getIsAuthInheritanceDetached()).thenReturn(true);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findInitiativeById(50L)).thenReturn(Optional.of(initiative));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(initiative).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq(true), eq("999"), any()
        );
        verify(nodeStaffingSubtreeUseCase).syncStaffingToSubtree(argThat(t -> subtreeContextMatches(
                t, NodeType.INITIATIVE, 50L, 1L, 11L, 12L, 13L, 14L, "999")));
    }

    @Test
    @DisplayName("MEASURE staffing 수정 성공")
    void updateStaffing_measure_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                20L,
                NodeType.MEASURE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(measureStaffingUseCase).updateStaffing(20L, 1L, true, 11L, 12L, 13L, 14L);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("staffing 담당자가 중복되면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenStaffingDuplicated() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                11L,
                11L,
                13L,
                14L
        );

        NodeModule module = mock(NodeModule.class);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeBusinessId()).thenReturn(1L);
        when(module.getPmoId()).thenReturn(21L);
        when(module.getModuleLeaderId()).thenReturn(22L);
        when(module.getModuleControllerId()).thenReturn(13L);
        when(module.getBoardCoachId()).thenReturn(14L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findModuleById(10L)).thenReturn(Optional.of(module));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_DUPLICATE_STAFFING);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("staffing 담당자가 null이면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenStaffingMissing() {
        // given
        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                null,
                12L,
                13L,
                14L
        );

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_INVALID_STAFFING);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("PMO staffing 대상자가 적합하지 않으면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenPmoCandidateNotEligible() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeModule module = mock(NodeModule.class);
        when(module.getIsTmp()).thenReturn(false);
        when(module.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findModuleById(10L)).thenReturn(Optional.of(module));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE);
        verify(candidateQueryUseCase).isEligibleForStaffing(11L, 1L, CandidateType.PMO);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("system admin은 PMO 권한 검사 없이 수정할 수 있다")
    void updateStaffing_allowsSystemAdmin() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                30L,
                NodeType.PROJECT,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeProject project = mock(NodeProject.class);
        when(project.getIsTmp()).thenReturn(false);
        when(project.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findProjectById(30L)).thenReturn(Optional.of(project));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(project).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq(true), eq("999"), any()
        );
        verify(nodeStaffingSubtreeUseCase).syncStaffingToSubtree(argThat(t -> subtreeContextMatches(
                t, NodeType.PROJECT, 30L, 1L, 11L, 12L, 13L, 14L, "999")));
    }

    @Test
    @DisplayName("staffing 대상자가 해당 역할 후보가 아니면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenAssignedUserNotEligible() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                40L,
                NodeType.WORKSTREAM,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeWorkstream workstream = mock(NodeWorkstream.class);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getIsAuthInheritanceDetached()).thenReturn(true);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findWorkstreamById(40L)).thenReturn(Optional.of(workstream));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, false);

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("요청 businessId와 실제 businessId가 다르면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenBusinessMismatch() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                50L,
                NodeType.INITIATIVE,
                999L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeInitiative initiative = mock(NodeInitiative.class);
        when(initiative.getIsTmp()).thenReturn(false);
        when(initiative.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findInitiativeById(50L)).thenReturn(Optional.of(initiative));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("tmp 노드는 staffing 수정이 불가능하다")
    void updateStaffing_throwsExceptionWhenNodeIsTmp() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                10L,
                NodeType.MODULE,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        NodeModule module = mock(NodeModule.class);
        when(module.getIsTmp()).thenReturn(true);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findModuleById(10L)).thenReturn(Optional.of(module));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("대상 노드가 없으면 예외를 던진다")
    void updateStaffing_throwsExceptionWhenTargetNodeNotFound() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                30L,
                NodeType.PROJECT,
                1L,
                true,
                11L,
                12L,
                13L,
                14L
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findProjectById(30L)).thenReturn(Optional.empty());

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_UPDATE_NOT_FOUND);
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }


    @Test
    @DisplayName("상속된 권한을 해제하고 staffing을 변경할 때")
    void updateStaffing_throwsExceptionWhenInheritedAndStaffingChanged() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                40L,
                NodeType.WORKSTREAM,
                1L,
                false,
                21L,
                22L,
                23L,
                24L
        );

        NodeWorkstream workstream = mock(NodeWorkstream.class);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getIsAuthInheritanceDetached()).thenReturn(true);
        when(workstream.getPmoId()).thenReturn(11L);
        when(workstream.getModuleLeaderId()).thenReturn(12L);
        when(workstream.getModuleControllerId()).thenReturn(13L);
        when(workstream.getBoardCoachId()).thenReturn(14L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findWorkstreamById(40L)).thenReturn(Optional.of(workstream));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_STAFFING_UPDATE_NOT_ALLOWED_WHEN_INHERITED);
        verify(candidateQueryUseCase, never()).isEligibleForStaffing(any(), any(), any());
        verify(workstream, never()).changeStaffing(any(), any(), any(), any(), any(), any(), any());
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    @Test
    @DisplayName("detached 권한만 변경할 때")
    void updateStaffing_allowsDetachedOnlyChange() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                40L,
                NodeType.WORKSTREAM,
                1L,
                false,
                11L,
                12L,
                13L,
                14L
        );

        NodeWorkstream workstream = mock(NodeWorkstream.class);
        when(workstream.getIsTmp()).thenReturn(false);
        when(workstream.getNodeBusinessId()).thenReturn(1L);
        when(workstream.getPmoId()).thenReturn(11L);
        when(workstream.getModuleLeaderId()).thenReturn(12L);
        when(workstream.getModuleControllerId()).thenReturn(13L);
        when(workstream.getBoardCoachId()).thenReturn(14L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeStaffingUpdatePort.findWorkstreamById(40L)).thenReturn(Optional.of(workstream));
        when(workstream.getIsAuthInheritanceDetached()).thenReturn(true);


        // when & then
        assertDoesNotThrow(() -> nodeStaffingUpdateService.updateStaffing(command));

        verify(candidateQueryUseCase, never()).isEligibleForStaffing(any(), any(), any());
        verify(workstream).changeStaffing(
                eq(11L), eq(12L), eq(13L), eq(14L), eq(false), eq("999"), any()
        );
        verify(nodeStaffingSubtreeUseCase, never()).syncStaffingToSubtree(any());
    }

    private static boolean subtreeContextMatches(
            NodeStaffingSubtreeContext t,
            NodeType type,
            Long nodeId,
            Long businessId,
            Long pmoId,
            Long moduleLeaderId,
            Long moduleControllerId,
            Long boardCoachId,
            String updId) {
        return t.anchorNodeType() == type
                && Objects.equals(t.anchorNodeId(), nodeId)
                && Objects.equals(t.businessId(), businessId)
                && Objects.equals(t.pmoId(), pmoId)
                && Objects.equals(t.moduleLeaderId(), moduleLeaderId)
                && Objects.equals(t.moduleControllerId(), moduleControllerId)
                && Objects.equals(t.boardCoachId(), boardCoachId)
                && Objects.equals(t.updId(), updId)
                && t.updDtm() != null;
    }

    private void mockEligible(Long userId, Long businessId, CandidateType candidateType, boolean eligible) {
        when(candidateQueryUseCase.isEligibleForStaffing(userId, businessId, candidateType))
                .thenReturn(eligible);
    }

    private void mockCurrentUser(Long userId) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(String.valueOf(userId), "N/A"));
    }

    private User createUser(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}
