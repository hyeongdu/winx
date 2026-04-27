package com.lge.winx.biz.biznodes.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserAuthorityStaffingQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingCandidatesDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingDto;
import com.lge.winx.biz.biznodes.application.dto.StaffingUserDto;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NodeStaffingContextQueryServiceTest {

    @Mock
    private NodeContextQueryPort nodeContextQueryPort;

    @Mock
    private NodeStaffingUserQueryPort nodeStaffingUserQueryPort;

    @Mock
    private UserAuthorityStaffingQueryPort userAuthorityStaffingQueryPort;

    @InjectMocks
    private NodeStaffingContextQueryService service;

    @Test
    @DisplayName("Measure context 조회 시 후보자와 현재 staffing 정보를 역할별로 구성한다")
    void getContext_buildsCandidatesAndAssignedStaffing() {
        // given
        Long nodeId = 1000L;
        Long businessId = 100L;
        String lang = "ko";

        NodeContextDto context = mock(NodeContextDto.class);
        when(context.getBusinessId()).thenReturn(businessId);
        when(context.getBusinessName()).thenReturn("Biz A");
        when(context.getFolderId()).thenReturn(null);
        when(context.getModuleId()).thenReturn(200L);
        when(context.getModuleName()).thenReturn("Module A");
        when(context.getWorkstreamId()).thenReturn(300L);
        when(context.getWorkstreamName()).thenReturn("Workstream A");
        when(context.getProjectId()).thenReturn(400L);
        when(context.getProjectName()).thenReturn("Project A");
        when(context.getInitiativeId()).thenReturn(500L);
        when(context.getInitiativeName()).thenReturn("Initiative A");
        when(context.getMeasureId()).thenReturn(nodeId);
        when(context.getMeasureName()).thenReturn("Measure A");
        when(context.getIsAuthInheritanceDetached()).thenReturn(Boolean.TRUE);

        when(context.getPmoId()).thenReturn(11L);
        when(context.getModuleLeaderId()).thenReturn(12L);
        when(context.getModuleControllerId()).thenReturn(13L);
        when(context.getBoardCoachId()).thenReturn(14L);
        when(context.getMeasureOwnerId()).thenReturn(15L);

        when(context.getStaffingUserIds()).thenReturn(List.of(11L, 12L, 13L, 14L, 15L));

        when(nodeContextQueryPort.findMeasureContext(nodeId)).thenReturn(Optional.of(context));

        UserStaffingDto pmo = assignedUser(
                11L, "PMO User", "pmo@test.com",
                "D1", "Dept 1", "P1", "Pos 1",
                Role.PMO.getCode(), "PMO",
                true, true
        );
        UserStaffingDto moduleLeader = assignedUser(
                12L, "Leader User", "leader@test.com",
                "D2", "Dept 2", "P2", "Pos 2",
                Role.MODULE_LEADER.getCode(), "Module Leader",
                true, true
        );
        UserStaffingDto moduleController = assignedUser(
                13L, "Controller User", "controller@test.com",
                "D3", "Dept 3", "P3", "Pos 3",
                Role.MODULE_CONTROLLER.getCode(), "Module Controller",
                true, true
        );
        UserStaffingDto boardCoach = assignedUser(
                14L, "Coach User", "coach@test.com",
                "D4", "Dept 4", "P4", "Pos 4",
                Role.BOARD_COACH.getCode(), "Board Coach",
                true, true
        );
        UserStaffingDto measureOwner = assignedUser(
                15L, "Owner User", "owner@test.com",
                "D5", "Dept 5", "P5", "Pos 5",
                Role.MEASURE_OWNER.getCode(), "Measure Owner",
                true, true
        );

        when(nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(
                eq(businessId), eq(List.of(11L, 12L, 13L, 14L, 15L)), eq(lang)
        )).thenReturn(List.of(pmo, moduleLeader, moduleController, boardCoach, measureOwner));

        when(userAuthorityStaffingQueryPort.findExactRoleCandidates(
                businessId, CandidateType.BOARD_COACH, lang
        )).thenReturn(List.of(
                new UserStaffingCandidateDto(
                        101L, "Board Coach Candidate", "bc@test.com",
                        "D10", "Dept 10", null, null, "P10", "Pos 10",
                        Role.BOARD_COACH.getCode(), "Board Coach"
                )
        ));

        when(userAuthorityStaffingQueryPort.findEligibleCandidates(
                businessId, CandidateType.MEASURE_OWNER, lang
        )).thenReturn(List.of(
                new UserStaffingCandidateDto(
                        201L, "Owner Candidate", "owner-c@test.com",
                        "D11", "Dept 11", null, null, "P11", "Pos 11",
                        Role.MEASURE_OWNER.getCode(), "Measure Owner"
                ),
                new UserStaffingCandidateDto(
                        202L, "Controller Candidate", "controller-c@test.com",
                        "D12", "Dept 12", null, null, "P12", "Pos 12",
                        Role.MODULE_CONTROLLER.getCode(), "Module Controller"
                ),
                new UserStaffingCandidateDto(
                        203L, "Leader Candidate", "leader-c@test.com",
                        "D13", "Dept 13", null, null, "P13", "Pos 13",
                        Role.MODULE_LEADER.getCode(), "Module Leader"
                ),
                new UserStaffingCandidateDto(
                        204L, "PMO Candidate", "pmo-c@test.com",
                        "D14", "Dept 14", null, null, "P14", "Pos 14",
                        Role.PMO.getCode(), "PMO"
                )
        ));

        // when
        NodeStaffingContextDto result = service.getContext("measure", nodeId, lang);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getNodeType()).isEqualTo("measure");
        assertThat(result.getNodeId()).isEqualTo(nodeId);
        assertThat(result.getNodeName()).isEqualTo("Measure A");
        assertThat(result.getIsAuthInheritanceDetached()).isTrue();

        NodeStaffingDto staffing = result.getStaffing();
        assertThat(staffing).isNotNull();

        assertThat(staffing.getPmo()).isNotNull();
        assertThat(staffing.getPmo().getId()).isEqualTo(11L);
        assertThat(staffing.getPmo().getEligible()).isTrue();

        assertThat(staffing.getModuleLeader()).isNotNull();
        assertThat(staffing.getModuleLeader().getId()).isEqualTo(12L);
        assertThat(staffing.getModuleLeader().getEligible()).isTrue();

        assertThat(staffing.getModuleController()).isNotNull();
        assertThat(staffing.getModuleController().getId()).isEqualTo(13L);
        assertThat(staffing.getModuleController().getEligible()).isTrue();

        assertThat(staffing.getBoardCoach()).isNotNull();
        assertThat(staffing.getBoardCoach().getId()).isEqualTo(14L);
        assertThat(staffing.getBoardCoach().getEligible()).isTrue();

        assertThat(staffing.getMeasureOwner()).isNotNull();
        assertThat(staffing.getMeasureOwner().getId()).isEqualTo(15L);
        assertThat(staffing.getMeasureOwner().getEligible()).isTrue();

        NodeStaffingCandidatesDto candidates = result.getCandidates();
        assertThat(candidates).isNotNull();

        assertThat(candidates.getBoardCoach()).hasSize(1);
        assertThat(candidates.getBoardCoach().get(0).getId()).isEqualTo(101L);

        assertThat(candidates.getMeasureOwner()).hasSize(4);
        assertThat(candidates.getMeasureOwner())
                .extracting(StaffingUserDto::getId)
                .containsExactly(202L, 203L, 201L, 204L);

        assertThat(candidates.getModuleController()).hasSize(3);
        assertThat(candidates.getModuleController())
                .extracting(StaffingUserDto::getId)
                .containsExactly(202L, 203L, 204L);

        assertThat(candidates.getModuleLeader()).hasSize(2);
        assertThat(candidates.getModuleLeader())
                .extracting(StaffingUserDto::getId)
                .containsExactly(203L, 204L);

        assertThat(candidates.getPmo()).hasSize(1);
        assertThat(candidates.getPmo().get(0).getId()).isEqualTo(204L);

        verify(nodeContextQueryPort).findMeasureContext(nodeId);
        verify(nodeStaffingUserQueryPort).findUsersByBusinessIdAndUserIds(
                businessId, List.of(11L, 12L, 13L, 14L, 15L), lang
        );
        verify(userAuthorityStaffingQueryPort).findExactRoleCandidates(
                businessId, CandidateType.BOARD_COACH, lang
        );
        verify(userAuthorityStaffingQueryPort).findEligibleCandidates(
                businessId, CandidateType.MEASURE_OWNER, lang
        );
    }

    @Test
    @DisplayName("현재 배정된 Board Coach 사용자가 Board Coach role이 아니면 eligible=false 이다")
    void getContext_whenAssignedBoardCoachIsNotExactMatch_marksIneligible() {
        // given
        Long nodeId = 2000L;
        Long businessId = 200L;
        String lang = "en";

        NodeContextDto context = mock(NodeContextDto.class);
        when(context.getBusinessId()).thenReturn(businessId);
        when(context.getBusinessName()).thenReturn("Biz B");
        when(context.getMeasureId()).thenReturn(nodeId);
        when(context.getMeasureName()).thenReturn("Measure B");
        when(context.getIsAuthInheritanceDetached()).thenReturn(Boolean.FALSE);
        when(context.getFolderId()).thenReturn(null);
        when(context.getModuleId()).thenReturn(null);
        when(context.getWorkstreamId()).thenReturn(null);
        when(context.getProjectId()).thenReturn(null);
        when(context.getInitiativeId()).thenReturn(null);

        when(context.getPmoId()).thenReturn(null);
        when(context.getModuleLeaderId()).thenReturn(null);
        when(context.getModuleControllerId()).thenReturn(null);
        when(context.getBoardCoachId()).thenReturn(30L);
        when(context.getMeasureOwnerId()).thenReturn(null);

        when(context.getStaffingUserIds()).thenReturn(List.of(30L));

        when(nodeContextQueryPort.findMeasureContext(nodeId)).thenReturn(Optional.of(context));

        // Board Coach 자리에 배정되어 있지만 실제 role 은 PMO
        UserStaffingDto assignedWrongCoach = assignedUser(
                30L, "Wrong Coach", "wrong@test.com",
                "D1", "Dept 1", "P1", "Pos 1",
                Role.PMO.getCode(), "PMO",
                true, true
        );

        when(nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(
                eq(businessId), eq(List.of(30L)), eq(lang)
        )).thenReturn(List.of(assignedWrongCoach));

        when(userAuthorityStaffingQueryPort.findExactRoleCandidates(
                businessId, CandidateType.BOARD_COACH, lang
        )).thenReturn(List.of());

        when(userAuthorityStaffingQueryPort.findEligibleCandidates(
                businessId, CandidateType.MEASURE_OWNER, lang
        )).thenReturn(List.of());

        // when
        NodeStaffingContextDto result = service.getContext("measure", nodeId, lang);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getIsAuthInheritanceDetached()).isFalse();
        assertThat(result.getStaffing()).isNotNull();
        assertThat(result.getStaffing().getBoardCoach()).isNotNull();
        assertThat(result.getStaffing().getBoardCoach().getId()).isEqualTo(30L);
        assertThat(result.getStaffing().getBoardCoach().getEligible()).isFalse();
    }

    private UserStaffingDto assignedUser(
            Long userId,
            String userName,
            String email,
            String departmentCode,
            String departmentName,
            String positionCode,
            String positionName,
            String roleCode,
            String roleName,
            Boolean userActive,
            Boolean userBusinessActive
    ) {
        UserStaffingDto dto = mock(UserStaffingDto.class);
        when(dto.getUserId()).thenReturn(userId);
        when(dto.getUserName()).thenReturn(userName);
        when(dto.getEmail()).thenReturn(email);
        when(dto.getDepartmentCode()).thenReturn(departmentCode);
        when(dto.getDepartmentName()).thenReturn(departmentName);
        when(dto.getPositionCode()).thenReturn(positionCode);
        when(dto.getPositionName()).thenReturn(positionName);
        when(dto.getRoleCode()).thenReturn(roleCode);
        when(dto.getRoleName()).thenReturn(roleName);
        when(dto.getUserActive()).thenReturn(userActive);
        when(dto.getUserBusinessActive()).thenReturn(userBusinessActive);
        return dto;
    }
}
