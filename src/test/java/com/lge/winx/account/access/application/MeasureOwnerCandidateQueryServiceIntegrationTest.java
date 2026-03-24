package com.lge.winx.account.access.application;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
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
    private CandidateQueryUseCase candidateQueryUseCase;

    @Test
    @DisplayName("Local DB lookup: returns measure owner and upper roles in the business")
    void getCandidates_returnsMeasureOwnerAndUpperRoles() {
        List<UserBusinessContextDto> candidates =
                candidateQueryUseCase.getCandidates(1L, CandidateType.MEASURE_OWNER, "ko");
        assertNotNull(candidates);
        assertTrue(candidates.stream().noneMatch(dto -> "01".equals(dto.getRoleCode())));
        System.out.println("candidates=" + candidates);
    }
}
