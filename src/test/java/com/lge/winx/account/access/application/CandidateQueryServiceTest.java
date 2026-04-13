package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserAuthorityStaffingQueryPort;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CandidateQueryServiceTest {

    @Mock
    private UserAuthorityStaffingQueryPort userAuthorityStaffingQueryPort;

    @InjectMocks
    private CandidateQueryService candidateQueryService;

    @Test
    @DisplayName("Board Coach 후보 조회 시 exact role 후보 조회를 사용한다")
    void getCandidates_whenBoardCoach_callsFindExactRoleCandidates() {
        // given
        Long businessId = 100L;
        String lang = "ko";
        List<UserStaffingCandidateDto> candidates = List.of(
                new UserStaffingCandidateDto(1L, "Kim", "kim@lge.com", "D1", "Dept 1", null, null, "P1", "Pos 1", "01", "Board Coach")
        );

        when(userAuthorityStaffingQueryPort.findExactRoleCandidates(
                businessId, CandidateType.BOARD_COACH, lang
        )).thenReturn(candidates);

        // when
        List<UserStaffingCandidateDto> result =
                candidateQueryService.getCandidates(businessId, CandidateType.BOARD_COACH, lang);

        // then
        assertThat(result).containsExactlyElementsOf(candidates);
        verify(userAuthorityStaffingQueryPort)
                .findExactRoleCandidates(businessId, CandidateType.BOARD_COACH, lang);
        verify(userAuthorityStaffingQueryPort, never())
                .findEligibleCandidates(businessId, CandidateType.BOARD_COACH, lang);
    }

    @Test
    @DisplayName("Measure Owner 후보 조회 시 eligible 후보 조회를 사용한다")
    void getCandidates_whenMeasureOwner_callsFindEligibleCandidates() {
        // given
        Long businessId = 200L;
        String lang = "ko";
        List<UserStaffingCandidateDto> candidates = List.of(
                new UserStaffingCandidateDto(2L, "Lee", "lee@lge.com", "D2", "Dept 2", null, null, "P2", "Pos 2", "02", "Measure Owner"),
                new UserStaffingCandidateDto(3L, "Park", "park@lge.com", "D3", "Dept 3", null, null, "P3", "Pos 3", "05", "PMO")
        );

        when(userAuthorityStaffingQueryPort.findEligibleCandidates(
                businessId, CandidateType.MEASURE_OWNER, lang
        )).thenReturn(candidates);

        // when
        List<UserStaffingCandidateDto> result =
                candidateQueryService.getCandidates(businessId, CandidateType.MEASURE_OWNER, lang);

        // then
        assertThat(result).containsExactlyElementsOf(candidates);
        verify(userAuthorityStaffingQueryPort)
                .findEligibleCandidates(businessId, CandidateType.MEASURE_OWNER, lang);
        verify(userAuthorityStaffingQueryPort, never())
                .findExactRoleCandidates(businessId, CandidateType.MEASURE_OWNER, lang);
    }

    @Test
    @DisplayName("Approver 후보 조회 시 eligible 후보 조회를 사용한다")
    void getCandidates_whenApprover_callsFindEligibleCandidates() {
        // given
        Long businessId = 300L;
        String lang = "en";
        List<UserStaffingCandidateDto> candidates = List.of(
                new UserStaffingCandidateDto(4L, "Choi", "choi@lge.com", "D4", "Dept 4", null, null, "P4", "Pos 4", "03", "Module Controller")
        );

        when(userAuthorityStaffingQueryPort.findEligibleCandidates(
                businessId, CandidateType.APPROVER, lang
        )).thenReturn(candidates);

        // when
        List<UserStaffingCandidateDto> result =
                candidateQueryService.getCandidates(businessId, CandidateType.APPROVER, lang);

        // then
        assertThat(result).containsExactlyElementsOf(candidates);
        verify(userAuthorityStaffingQueryPort)
                .findEligibleCandidates(businessId, CandidateType.APPROVER, lang);
        verify(userAuthorityStaffingQueryPort, never())
                .findExactRoleCandidates(businessId, CandidateType.APPROVER, lang);
    }
}
