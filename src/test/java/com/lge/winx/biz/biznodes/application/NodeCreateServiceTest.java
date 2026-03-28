package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeCreateServiceTest {

    @Mock
    private NodeCreatePort nodeCreatePort;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Mock
    private CandidateQueryUseCase candidateQueryUseCase;

    @Mock
    private NodeMeasureCommandUseCase nodeMeasureCommandUseCase;

    @Mock
    private InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    @InjectMocks
    private NodeCreateService nodeCreateService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("MODULE 생성 성공")
    void createModule_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                1L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(false);
        when(userBusinessRoleQueryUseCase.findRoleCode(999L, 1L))
                .thenReturn(Optional.of(Role.PMO.getCode()));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        when(nodeCreatePort.saveModule(any())).thenReturn(1001L);

        // when
        NodeCreateResult result = nodeCreateService.create(command);

        // then
        assertThat(result)
                .extracting("id", "type", "name")
                .containsExactly(1001L, NodeType.MODULE, "Module A");

        verify(nodeCreatePort).saveModule(any());
        verify(nodeMeasureCommandUseCase, never()).create(any());
    }

    @Test
    @DisplayName("MEASURE 생성 성공")
    void createMeasure_success() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MEASURE,
                "Measure A",
                NodeType.INITIATIVE,
                50L,
                1L,
                11L,
                12L,
                13L,
                14L,
                10L
        );

        NodeInitiative initiative = mock(NodeInitiative.class);
        when(initiative.getNodeBusinessId()).thenReturn(1L);

        InitiativeContextDto context = mock(InitiativeContextDto.class);
        when(context.getModuleId()).thenReturn(20L);
        when(context.getWorkstreamId()).thenReturn(30L);
        when(context.getProjectId()).thenReturn(40L);
        when(context.getInitiativeId()).thenReturn(50L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(false);
        when(userBusinessRoleQueryUseCase.findRoleCode(999L, 1L))
                .thenReturn(Optional.of(Role.PMO.getCode()));

        when(nodeCreatePort.findInitiative(50L)).thenReturn(Optional.of(initiative));
        when(initiativeContextQueryUseCase.getContext(50L)).thenReturn(context);

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);
        mockEligible(10L, 1L, CandidateType.MEASURE_OWNER, true);

        when(nodeMeasureCommandUseCase.create(any(CreateNodeMeasureRequest.class))).thenReturn(2001L);

        // when
        NodeCreateResult result = nodeCreateService.create(command);

        // then
        assertThat(result)
                .extracting("id", "type", "name")
                .containsExactly(2001L, NodeType.MEASURE, "Measure A");

        ArgumentCaptor<CreateNodeMeasureRequest> captor = ArgumentCaptor.forClass(CreateNodeMeasureRequest.class);
        verify(nodeMeasureCommandUseCase).create(captor.capture());

        CreateNodeMeasureRequest request = captor.getValue();
        assertThat(request.getName()).isEqualTo("Measure A");
        assertThat(request.getBusinessId()).isEqualTo(1L);
        assertThat(request.getModuleId()).isEqualTo(20L);
        assertThat(request.getWorkstreamId()).isEqualTo(30L);
        assertThat(request.getProjectId()).isEqualTo(40L);
        assertThat(request.getInitiativeId()).isEqualTo(50L);
        assertThat(request.getMeasureOwnerId()).isEqualTo(10L);
        assertThat(request.getPmoId()).isEqualTo(11L);
        assertThat(request.getModuleLeaderId()).isEqualTo(12L);
        assertThat(request.getModuleControllerId()).isEqualTo(13L);
        assertThat(request.getBoardCoachId()).isEqualTo(14L);
    }

    @Test
    @DisplayName("staffing 담당자가 중복되면 예외를 던진다")
    void create_throwsExceptionWhenStaffingIsDuplicated() {
        // given
        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                1L,
                1L,
                11L,
                11L,
                13L,
                14L,
                null
        );

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_CREATE_DUPLICATE_STAFFING);
    }

    @Test
    @DisplayName("요청 사용자가 PMO가 아니면 생성할 수 없다")
    void create_throwsExceptionWhenRequesterIsNotPmo() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                1L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(false);
        when(userBusinessRoleQueryUseCase.findRoleCode(999L, 1L))
                .thenReturn(Optional.of(Role.MODULE_LEADER.getCode()));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_CREATE_UNAUTHORIZED);
        verify(candidateQueryUseCase, never()).isEligibleForStaffing(any(), any(), any());
    }

    @Test
    @DisplayName("system admin은 PMO가 아니어도 생성할 수 있다")
    void create_allowsSystemAdmin() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                1L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(true);

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        when(nodeCreatePort.saveModule(any())).thenReturn(3001L);

        // when
        NodeCreateResult result = nodeCreateService.create(command);

        // then
        assertThat(result)
                .extracting("id", "type", "name")
                .containsExactly(3001L, NodeType.MODULE, "Module A");

        verify(userBusinessRoleQueryUseCase, never()).findRoleCode(any(), any());
        verify(nodeCreatePort).saveModule(any());
    }

    @Test
    @DisplayName("staffing 대상자가 해당 역할 후보가 아니면 예외를 던진다")
    void create_throwsExceptionWhenAssignedUserIsNotEligible() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                1L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(false);
        when(userBusinessRoleQueryUseCase.findRoleCode(999L, 1L))
                .thenReturn(Optional.of(Role.PMO.getCode()));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, false);

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.ACCESS_DENIED);
    }

    @Test
    @DisplayName("MEASURE 생성 시 measureOwner가 없으면 예외를 던진다")
    void createMeasure_throwsExceptionWhenMeasureOwnerIsMissing() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MEASURE,
                "Measure A",
                NodeType.INITIATIVE,
                50L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        NodeInitiative initiative = mock(NodeInitiative.class);
        when(initiative.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(999L)).thenReturn(false);
        when(userBusinessRoleQueryUseCase.findRoleCode(999L, 1L))
                .thenReturn(Optional.of(Role.PMO.getCode()));

        when(nodeCreatePort.findInitiative(50L)).thenReturn(Optional.of(initiative));

        mockEligible(11L, 1L, CandidateType.PMO, true);
        mockEligible(12L, 1L, CandidateType.MODULE_LEADER, true);
        mockEligible(13L, 1L, CandidateType.MODULE_CONTROLLER, true);
        mockEligible(14L, 1L, CandidateType.BOARD_COACH, true);

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
    }

    @Test
    @DisplayName("요청 businessId와 parent 기준 businessId가 다르면 예외를 던진다")
    void create_throwsExceptionWhenBusinessMismatch() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.FOLDER,
                10L,
                999L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        NodeFolder folder = mock(NodeFolder.class);
        when(folder.getNodeBusinessId()).thenReturn(1L);

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeCreatePort.findFolder(10L)).thenReturn(Optional.of(folder));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_CREATE_BUSINESS_MISMATCH);
    }

    @Test
    @DisplayName("parent를 찾지 못하면 예외를 던진다")
    void create_throwsExceptionWhenParentNotFound() {
        // given
        mockCurrentUser(999L);
        User loginUser = createUser(999L);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.FOLDER,
                10L,
                1L,
                11L,
                12L,
                13L,
                14L,
                null
        );

        when(userExistenceUseCase.findById(999L)).thenReturn(Optional.of(loginUser));
        when(nodeCreatePort.findFolder(10L)).thenReturn(Optional.empty());

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeCreateService.create(command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.NODE_PARENT_NOT_FOUND);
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