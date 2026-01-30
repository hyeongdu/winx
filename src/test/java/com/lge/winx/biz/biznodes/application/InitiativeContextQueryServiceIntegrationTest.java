package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class InitiativeContextQueryServiceIntegrationTest {

    @Autowired
    private InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    @Test
    @DisplayName("Local DB lookup for initiativeId=1")
    void getContext_localDb() {
        InitiativeContextDto context = initiativeContextQueryUseCase.getContext(1L);
        System.out.println("initiativeContext=" + context);
    }
}
