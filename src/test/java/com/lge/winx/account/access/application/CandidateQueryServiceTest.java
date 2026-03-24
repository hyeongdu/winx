package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import com.lge.winx.account.user.enums.Role;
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
    private UserBusinessCandidateQueryPort userBusinessCandidateQueryPort;

    @InjectMocks
    private CandidateQueryService candidateQueryService;

    @Test
    @DisplayName("Measure Owner 후보 조회 시 Measure Owner 이상 역할 사용자 목록을 응답한다")
    void getCandidates_whenMeasureOwner_returnsCandidatesWithMeasureOwnerMinimumLevel() {
        // Given
        List<UserBusinessContextDto> candidates = List.of(
                new UserBusinessContextDto(1L, "Kim", 100L, "Biz A", "02", "Measure Owner", "D1", "Dept 1"),
                new UserBusinessContextDto(2L, "Lee", 100L, "Biz A", "05", "PMO", "D2", "Dept 2"));
        when(userBusinessCandidateQueryPort.findCandidatesByMinimumRoleLevel(100L, Role.MEASURE_OWNER.getLevel(), "ko"))
                .thenReturn(candidates);

        // When
        List<UserBusinessContextDto> result = candidateQueryService.getCandidates(100L, CandidateType.MEASURE_OWNER, "ko");

        // Then
        assertThat(result).containsExactlyElementsOf(candidates);
        verify(userBusinessCandidateQueryPort)
                .findCandidatesByMinimumRoleLevel(100L, Role.MEASURE_OWNER.getLevel(), "ko");
    }

    @Test
    @DisplayName("승인자 후보 조회 시 Module Controller 이상 역할 사용자 목록을 응답한다")
    void getCandidates_whenApprover_returnsCandidatesWithApproverMinimumLevel() {
        // Given
        List<UserBusinessContextDto> candidates = List.of(
                new UserBusinessContextDto(3L, "Park", 200L, "Biz B", "03", "Module Controller", "D3", "Dept 3"));
        when(userBusinessCandidateQueryPort.findCandidatesByMinimumRoleLevel(200L, Role.MODULE_CONTROLLER.getLevel(), "en"))
                .thenReturn(candidates);

        // When
        List<UserBusinessContextDto> result = candidateQueryService.getCandidates(200L, CandidateType.APPROVER, "en");

        // Then
        assertThat(result).containsExactlyElementsOf(candidates);
        verify(userBusinessCandidateQueryPort)
                .findCandidatesByMinimumRoleLevel(200L, Role.MODULE_CONTROLLER.getLevel(), "en");
    }
}
