package com.lge.winx.account.access.application;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.MeasureOwnerCandidateQueryUseCase;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class MeasureOwnerCandidateQueryServiceIntegrationTest {

    @Autowired
    private MeasureOwnerCandidateQueryUseCase measureOwnerCandidateQueryUseCase;

    @Test
    @DisplayName("Local DB lookup: board coach user cannot be measure owner (initiativeId=1, userId=40)")
    void getCandidates_boardCoach_throws() {
        assertThrows(CustomApiException.class,
                () -> measureOwnerCandidateQueryUseCase.getCandidates(1L, 40L));
    }

    @Test
    @DisplayName("Local DB lookup: pmo user returns candidates excluding owners/board coach (initiativeId=1, userId=2)")
    void getCandidates_pmo_excludesOwnersAndBoardCoach() {
        List<UserBusinessContextDto> candidates = measureOwnerCandidateQueryUseCase.getCandidates(1L, 2L);
        assertNotNull(candidates);
        Set<Long> userIds = candidates.stream()
                .map(UserBusinessContextDto::getUserId)
                .collect(Collectors.toSet());
        assertTrue(userIds.stream().noneMatch(id -> Set.of(2L, 31L, 32L, 3L, 40L).contains(id)));
        assertTrue(candidates.stream().noneMatch(dto -> "01".equals(dto.getRoleCode())));
        System.out.println("candidates=" + candidates);
    }

    @Test
    @DisplayName("Local DB lookup: measure owner returns self when not an owner (initiativeId=1, userId=8)")
    void getCandidates_measureOwner_returnsSelf() {
        List<UserBusinessContextDto> candidates = measureOwnerCandidateQueryUseCase.getCandidates(1L, 8L);
        assertNotNull(candidates);
        assertTrue(candidates.size() == 1);
        assertTrue(candidates.get(0).getUserId().equals(8L));
    }

    @Test
    @DisplayName("Local DB lookup: measure owner already assigned as board coach (initiativeId=1, userId=32)")
    void getCandidates_measureOwnerAlreadyAssigned_throws() {
        assertThrows(CustomApiException.class,
                () -> measureOwnerCandidateQueryUseCase.getCandidates(1L, 32L));
    }
}
