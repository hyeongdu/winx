package com.lge.winx.account.access.application;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.MeasureOwnerCandidateQueryUseCase;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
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
    @DisplayName("Local DB lookup: board coach cannot query candidates (businessId=1, userId=40)")
    void getCandidates_boardCoach_throws() {
        assertThrows(CustomApiException.class,
                () -> measureOwnerCandidateQueryUseCase.getCandidates(1L, 40L));
    }

    @Test
    @DisplayName("Local DB lookup: pmo user returns candidates (businessId=1, userId=2)")
    void getCandidates_pmo_returnsCandidates() {
        List<UserBusinessContextDto> candidates = measureOwnerCandidateQueryUseCase.getCandidates(1L, 2L);
        assertNotNull(candidates);
        assertTrue(candidates.stream().noneMatch(dto -> "01".equals(dto.getRoleCode())));
        System.out.println("candidates=" + candidates);
    }
}
