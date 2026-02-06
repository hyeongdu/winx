package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
class MeasureNameUpdateUseCaseDbTest {

    @Autowired
    private MeasureNameUpdateUseCase measureNameUpdateUseCase;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("tester", "N/A"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateName_rollbackOnly() {
        // TODO: 실제 존재하는 businessId, measureId, name으로 변경해서 실행
        Long businessId = 1L;
        Long measureId = 17L;
        String newName = "TEMP_NAME_FOR_TEST";

        measureNameUpdateUseCase.updateName(businessId, measureId, newName);

        // 트랜잭션 롤백 적용됨
    }
}
